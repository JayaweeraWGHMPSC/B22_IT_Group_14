package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.function.Supplier;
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
    // Exclude <body class="modal-open"> by targeting only dialog/modal content containers
    private static final By CONFIRM_DIALOG = By.xpath(
            "//*[@role='dialog' and not(self::body)]"
                    + " | //div[contains(concat(' ', normalize-space(@class), ' '), ' modal-content ')]"
                    + " | //div[contains(concat(' ', normalize-space(@class), ' '), ' modal-dialog ')]"
                    + " | //div[contains(concat(' ', normalize-space(@class), ' '), ' modal ') and not(contains(@class,'modal-open')) and not(self::body)]"
    );
    private static final By CONFIRM_DELETE_BUTTON = By.xpath(
            "(//*[@role='dialog' and not(self::body)]//button[normalize-space(.)='Delete']"
                    + " | //div[contains(concat(' ', normalize-space(@class), ' '), ' modal-content ')]//button[normalize-space(.)='Delete']"
                    + " | //div[contains(concat(' ', normalize-space(@class), ' '), ' modal-dialog ')]//button[normalize-space(.)='Delete'])[last()]"
    );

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
        WebElement oldBody = driver.findElements(By.cssSelector("table tbody")).stream().findFirst().orElse(null);
        Select select = new Select(waitVisible(PARENT_FILTER));
        select.selectByVisibleText(parentName);
        waitForUrlContains("parentId=");
        if (oldBody != null) {
            try {
                wait.until(ExpectedConditions.stalenessOf(oldBody));
            } catch (Exception ignored) {
                // In-place updates reuse tbody; getters below retry on stale rows.
            }
        }
    }

    public void clickColumnHeader(String headerText) {
        String thXpath = "//table//thead//th[contains(normalize-space(.), " + xpathLiteral(headerText) + ")]";
        By innerClickable = By.xpath(thXpath + "//button | " + thXpath + "//a | " + thXpath + "//*[@role='button']");
        List<WebElement> controls = driver.findElements(innerClickable);
        if (!controls.isEmpty()) {
            wait.until(ExpectedConditions.elementToBeClickable(controls.get(0))).click();
        } else {
            click(By.xpath(thXpath));
        }
    }

    public String getColumnHeaderText(String headerText) {
        By header = By.xpath("//table//thead//th[contains(normalize-space(.), " + xpathLiteral(headerText) + ")]");
        return retryOnStale(() -> waitVisible(header).getText().trim());
    }

    public boolean hasDescendingSortIndicator(String headerText) {
        By header = By.xpath("//table//thead//th[contains(normalize-space(.), " + xpathLiteral(headerText) + ")]");
        return retryOnStale(() -> {
            WebElement th = waitVisible(header);
            String text = th.getText();
            if (text.contains("↓") || text.contains("▼") || text.toLowerCase().contains("desc")) {
                return true;
            }
            String ariaSort = th.getAttribute("aria-sort");
            if ("descending".equalsIgnoreCase(ariaSort)) {
                return true;
            }
            String html = th.getAttribute("innerHTML");
            String lowerHtml = html == null ? "" : html.toLowerCase();
            return lowerHtml.contains("arrow-down")
                    || lowerHtml.contains("sort-down")
                    || lowerHtml.contains("caret-down")
                    || lowerHtml.contains("chevron-down")
                    || lowerHtml.contains("desc")
                    || lowerHtml.contains("180");
        });
    }

    private <T> T retryOnStale(Supplier<T> action) {
        return wait.ignoring(StaleElementReferenceException.class).until(driver -> action.get());
    }

    private List<String> getColumnTexts(int columnIndex) {
        return retryOnStale(() -> driver.findElements(TABLE_ROWS).stream()
                .map(row -> row.findElements(By.tagName("td")))
                .filter(cells -> cells.size() >= 3)
                .map(cells -> cells.get(columnIndex).getText().trim())
                .collect(Collectors.toList()));
    }

    public List<WebElement> getDataRows() {
        return retryOnStale(() -> driver.findElements(TABLE_ROWS).stream()
                .filter(row -> row.findElements(By.tagName("td")).size() >= 3)
                .collect(Collectors.toList()));
    }

    public List<Integer> getDisplayedIds() {
        return getColumnTexts(0).stream()
                .map(Integer::parseInt)
                .collect(Collectors.toList());
    }

    public List<String> getDisplayedNames() {
        return getColumnTexts(1);
    }

    public List<String> getDisplayedParents() {
        return getColumnTexts(2);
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
        return retryOnStale(() -> waitVisible(CONFIRM_DIALOG).getText().trim());
    }

    public void confirmDeleteInDialog() {
        click(CONFIRM_DELETE_BUTTON);
    }

    public String getParentCellForCategory(String categoryName) {
        By parentCell = By.xpath("//table//tbody//tr[td[2][normalize-space(.)=" + xpathLiteral(categoryName) + "]]/td[3]");
        return retryOnStale(() -> waitVisible(parentCell).getText().trim());
    }
}
