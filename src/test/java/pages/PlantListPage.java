package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.Map;

/** Admin Plants page: list, search, category filter, sorting, paging and delete. */
public class PlantListPage extends BasePage {

    private static final By ROWS = By.cssSelector("#plants-body tr");
    private static final By SEARCH_BOX = testId("plant-search");
    private static final By CATEGORY_FILTER = testId("plant-category-filter");

    public record Row(String name, String category, String mainCategory, String price, String quantity,
                      boolean lowBadge, boolean yellowBadge, boolean mainCategorySmallGrey, String actions) {
    }

    public PlantListPage(WebDriver driver) {
        super(driver);
    }

    private static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    public void open() {
        openPath("/admin/plants");
        waitUntilLoaded();
    }

    public void waitUntilLoaded() {
        wait.until(d -> (Boolean) ((JavascriptExecutor) d).executeScript(
                "const b = document.querySelector('#plants-body');"
                        + "return !!b && b.rows.length > 0 && !b.innerText.includes('Loading')"));
    }

    /** Runs an action, then waits until the table has been drawn again. */
    private void andWaitForTable(Runnable action) {
        WebElement oldRow = driver.findElement(ROWS);
        action.run();
        wait.until(ExpectedConditions.stalenessOf(oldRow));
        waitUntilLoaded();
    }

    // read in one script call so a table refresh can't leave us with stale elements
    @SuppressWarnings("unchecked")
    public List<Row> rows() {
        List<Map<String, Object>> rows = (List<Map<String, Object>>) ((JavascriptExecutor) driver).executeScript("""
                const text = (row, css) => row.querySelector(css)?.innerText.trim() ?? '';
                return [...document.querySelectorAll('#plants-body tr')].filter(r => r.querySelector('.plant-name')).map(r => {
                  const badge = r.querySelector('.plant-quantity .badge');
                  const main = r.querySelector('.category-main');
                  return {
                    name: text(r, '.plant-name'), category: text(r, '.category-sub'), main: text(r, '.category-main'),
                    price: text(r, '.plant-price'), quantity: text(r, '.quantity-value'),
                    low: badge?.innerText.trim() === 'Low',
                    yellow: !!badge && badge.classList.contains('text-bg-warning'),
                    smallGrey: !!main && main.classList.contains('small') && main.classList.contains('text-muted'),
                    actions: [...r.cells[4].querySelectorAll('a, button')].map(a => a.innerText.trim()).join(', ')
                  };
                });
                """);
        return rows.stream().map(r -> new Row((String) r.get("name"), (String) r.get("category"),
                (String) r.get("main"), (String) r.get("price"), (String) r.get("quantity"), (Boolean) r.get("low"),
                (Boolean) r.get("yellow"), (Boolean) r.get("smallGrey"), (String) r.get("actions"))).toList();
    }

    public List<String> names() {
        return rows().stream().map(Row::name).toList();
    }

    public Row row(String plantName) {
        return rows().stream().filter(r -> r.name().equals(plantName)).findFirst()
                .orElseThrow(() -> new AssertionError(plantName + " is not in the list " + names()));
    }

    public List<String> headers() {
        return driver.findElements(By.cssSelector("#plants-table thead th")).stream()
                .map(th -> th.getText().trim()).toList();
    }

    public boolean isAddPlantDisplayed() {
        return waitVisible(testId("add-plant")).isDisplayed();
    }

    public String tableText() {
        return waitVisible(By.id("plants-body")).getText().trim();
    }

    public String summary() {
        return driver.findElement(testId("list-summary")).getText().trim();
    }

    // ---------- search and filter ----------

    public void search(String text) {
        type(SEARCH_BOX, text);
        andWaitForTable(() -> click(testId("plant-search-button")));
    }

    public void clearSearchAndPressEnter() {
        waitVisible(SEARCH_BOX).clear();
        andWaitForTable(() -> driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER));
    }

    public String searchText() {
        return waitVisible(SEARCH_BOX).getDomProperty("value");
    }

    public void chooseCategory(String option) {
        andWaitForTable(() -> new Select(waitVisible(CATEGORY_FILTER)).selectByVisibleText(option));
    }

    public String selectedCategory() {
        return new Select(waitVisible(CATEGORY_FILTER)).getFirstSelectedOption().getText().trim();
    }

    public String firstCategoryOption() {
        return new Select(waitVisible(CATEGORY_FILTER)).getOptions().get(0).getText().trim();
    }

    public List<String> categoryGroup(String mainCategory) {
        return driver.findElements(By.xpath("//select[@id='categoryId']/optgroup[@label=" + xpathLiteral(mainCategory)
                + "]/option")).stream().map(o -> o.getText().trim()).toList();
    }

    // ---------- sorting and paging ----------

    private WebElement header(String name) {
        return waitVisible(By.xpath("//table[@id='plants-table']//th[normalize-space(.)=" + xpathLiteral(name) + "]"));
    }

    public void clickHeader(String name) {
        andWaitForTable(() -> header(name).findElement(By.tagName("button")).click());
    }

    /** "up", "down" or "none", from the arrow icon shown in the header. */
    public String sortArrow(String name) {
        String icon = " " + header(name).findElement(By.cssSelector(".sort-icon")).getDomAttribute("class") + " ";
        return icon.contains(" bi-arrow-up ") ? "up" : icon.contains(" bi-arrow-down ") ? "down" : "none";
    }

    /** Clicks the header text itself. Returns true when that changed the table or there is a button to click. */
    public boolean reactsToClick(String headerName) {
        WebElement header = header(headerName);
        WebElement firstRow = driver.findElement(ROWS);
        String url = driver.getCurrentUrl();
        header.click();
        boolean sameTable = firstRow.isDisplayed() && driver.getCurrentUrl().equals(url);
        return !sameTable || !header.findElements(By.cssSelector("a, button")).isEmpty();
    }

    public void goToPage(int number) {
        andWaitForTable(() -> scrollAndClick(By.cssSelector("button[aria-label='Page " + number + "']")));
    }

    public String currentPage() {
        return waitVisible(By.cssSelector("[data-testid='pagination'] [aria-current='page']")).getText().trim();
    }

    /** Changes one value in the address, for example page=99, and opens it. */
    public void openWithParameter(String name, String value) {
        String url = driver.getCurrentUrl();
        String changed = url.replaceAll("([?&]" + name + "=)[^&]*", "$1" + value);
        if (changed.equals(url)) {
            throw new IllegalStateException(name + " is not in the address " + url);
        }
        driver.get(changed);
        waitUntilLoaded();
    }

    public void refresh() {
        driver.navigate().refresh();
        waitUntilLoaded();
    }

    public void goBack() {
        driver.navigate().back();
        waitForUrlContainsExcluding("/admin/plants", "/edit/");
        waitUntilLoaded();
    }

    // ---------- row actions ----------

    private static String rowXpath(String plantName) {
        return "//tbody[@id='plants-body']/tr[td[1][normalize-space(.)=" + xpathLiteral(plantName) + "]]";
    }

    public void clickEdit(String plantName) {
        scrollAndClick(By.xpath(rowXpath(plantName) + "//a[contains(@class,'btn-edit')]"));
    }

    public void clickDelete(String plantName) {
        scrollAndClick(By.xpath(rowXpath(plantName) + "//button[contains(@class,'btn-delete')]"));
    }

    public String dialogMessage() {
        return waitVisible(testId("confirm-message")).getText().trim();
    }

    public List<String> dialogButtons() {
        return driver.findElements(By.cssSelector("[data-testid='confirm-dialog'] .modal-footer button")).stream()
                .map(b -> b.getText().trim()).toList();
    }

    public void waitUntilNotListed(String plantName) {
        wait.until(d -> !names().contains(plantName));
    }

    public void logOut() {
        click(testId("nav-logout"));
        waitForUrlContains("/admin/login");
    }

    private void scrollAndClick(By locator) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'})", waitVisible(locator));
        click(locator);
    }
}
