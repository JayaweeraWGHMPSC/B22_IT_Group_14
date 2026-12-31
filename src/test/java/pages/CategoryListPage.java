package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.stream.Collectors;

public class CategoryListPage extends BasePage {

    private static final By SEARCH_INPUT = By.cssSelector("input[placeholder*='Category name' i], input[name='search']");
    private static final By SEARCH_BUTTON = By.xpath("//button[normalize-space(.)='Search']");
    private static final By RESET_BUTTON = By.xpath("//button[normalize-space(.)='Reset']");
    private static final By PARENT_FILTER = By.xpath("//label[contains(normalize-space(.),'Parent category')]/following::select[1] | //select[contains(@name,'parent')]");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By SUMMARY_LINE = By.xpath("//*[starts-with(normalize-space(.), 'Showing ')]");
    private static final By PAGINATION_NEXT = By.xpath("//button[normalize-space(.)='Next'] | //a[normalize-space(.)='Next']");
    private static final By PAGINATION_PREV = By.xpath("//button[normalize-space(.)='Previous'] | //a[normalize-space(.)='Previous']");
    private static final By CONFIRM_DIALOG = By.xpath("//*[@role='dialog' or contains(@class,'modal')]");

    public CategoryListPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/admin/categories");
        waitVisible(SEARCH_INPUT);
    }

    public void search(String text) {
        type(SEARCH_INPUT, text);
        click(SEARCH_BUTTON);
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(By.xpath("//*[contains(normalize-space(.),'No category found')]")),
                ExpectedConditions.urlContains("search=")
        ));
    }

    public void clickReset() {
        click(RESET_BUTTON);
        wait.until(driver -> !driver.getCurrentUrl().contains("search="));
    }

    public String getSearchInputValue() {
        return waitVisible(SEARCH_INPUT).getAttribute("value");
    }

    public void filterByParent(String parentName) {
        Select select = new Select(waitVisible(PARENT_FILTER));
        select.selectByVisibleText(parentName);
        waitForUrlContains("parentId=");
    }

    public void clickColumnHeader(String headerText) {
        By header = By.xpath("//table//thead//th[contains(normalize-space(.), " + xpathLiteral(headerText) + ")]");
        click(header);
    }

    public String getColumnHeaderText(String headerText) {
        By header = By.xpath("//table//thead//th[contains(normalize-space(.), " + xpathLiteral(headerText) + ")]");
        return waitVisible(header).getText().trim();
    }

    public List<WebElement> getDataRows() {
        return driver.findElements(TABLE_ROWS).stream()
                .filter(row -> row.findElements(By.tagName("td")).size() >= 3)
                .collect(Collectors.toList());
    }

    public List<Integer> getDisplayedIds() {
        return getDataRows().stream()
                .map(row -> Integer.parseInt(row.findElements(By.tagName("td")).get(0).getText().trim()))
                .collect(Collectors.toList());
    }

    public List<String> getDisplayedNames() {
        return getDataRows().stream()
                .map(row -> row.findElements(By.tagName("td")).get(1).getText().trim())
                .collect(Collectors.toList());
    }

    public List<String> getDisplayedParents() {
        return getDataRows().stream()
                .map(row -> row.findElements(By.tagName("td")).get(2).getText().trim())
                .collect(Collectors.toList());
    }

    public String getSummaryText() {
        List<WebElement> matches = driver.findElements(SUMMARY_LINE);
        if (matches.isEmpty()) {
            return "";
        }
        return matches.get(0).getText().trim();
    }

    public boolean isPaginationDisplayed() {
        return !driver.findElements(PAGINATION_PREV).isEmpty() && !driver.findElements(PAGINATION_NEXT).isEmpty();
    }

    public boolean isEmptyMessageDisplayed(String message) {
        By emptyLocator = By.xpath("//*[contains(normalize-space(.), " + xpathLiteral(message) + ")]");
        return waitVisible(emptyLocator).isDisplayed();
    }

    public void clickDeleteForCategory(String categoryName) {
        By deleteBtn = By.xpath("//table//tbody//tr[td[2][normalize-space(.)=" + xpathLiteral(categoryName) + "]]//button[normalize-space(.)='Delete']");
        click(deleteBtn);
    }

    public String getConfirmDialogText() {
        return waitVisible(CONFIRM_DIALOG).getText().trim();
    }

    public void confirmDeleteInDialog() {
        By confirmBtn = By.xpath("(//*[@role='dialog' or contains(@class,'modal')]//button[normalize-space(.)='Delete'])[last()]");
        click(confirmBtn);
    }

    public String getParentCellForCategory(String categoryName) {
        By parentCell = By.xpath("//table//tbody//tr[td[2][normalize-space(.)=" + xpathLiteral(categoryName) + "]]/td[3]");
        return waitVisible(parentCell).getText().trim();
    }
}
