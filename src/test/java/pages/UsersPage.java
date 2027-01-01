package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/** Admin Users page. Also reads the table and summary line that every Admin list page shares. */
public class UsersPage extends BasePage {

    private static final By ROWS = By.cssSelector("table tbody tr");
    private static final By SUMMARY = By.cssSelector("[data-testid='list-summary']");
    private static final By SEARCH_BOX = By.cssSelector("[data-testid='user-search']");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='user-search-button']");
    private static final By STATUS_FILTER = By.cssSelector("[data-testid='user-status-filter']");
    private static final By DATE_HEADER = By.cssSelector("th[data-sort='registeredDate']");
    private static final By PAGE_BUTTONS = By.cssSelector("[data-testid='pagination'] button");
    private static final By DIALOG = By.cssSelector("[data-testid='confirm-dialog']");

    public UsersPage(WebDriver driver) {
        super(driver);
    }

    // ---------- Shared by all Admin list pages ----------

    public void openList(String pathAndQuery) {
        openPath(pathAndQuery);
        // The table can be redrawn while it is being read, so a stale row means "try again".
        wait.ignoring(StaleElementReferenceException.class).until(d -> {
            List<WebElement> rows = d.findElements(ROWS);
            return !rows.isEmpty() && !rows.get(0).getText().contains("Loading");
        });
    }

    /** Runs an action, then waits until the table has been drawn again. */
    private void andWaitForTable(Runnable action) {
        WebElement oldRow = driver.findElement(ROWS);
        action.run();
        wait.until(ExpectedConditions.stalenessOf(oldRow));
        waitVisible(ROWS);
    }

    public String getSummary() {
        return driver.findElement(SUMMARY).getText().trim();
    }

    /** "Showing 1–10 of 12 users" gives 12. An empty summary means no records. */
    public int getTotalFromSummary() {
        String summary = getSummary();
        return summary.isEmpty() ? 0 : Integer.parseInt(summary.replaceAll(".* of ([\\d,]+) .*", "$1").replace(",", ""));
    }

    public boolean plantHasLowBadge(String plantName) {
        WebElement row = waitVisible(By.xpath("//tbody/tr[td[normalize-space(.)=" + xpathLiteral(plantName) + "]]"));
        return row.findElements(By.cssSelector(".badge")).stream().anyMatch(badge -> badge.getText().trim().equals("Low"));
    }

    // ---------- Users table ----------

    public void open() {
        openList("/admin/users");
    }

    /** Opens the list showing only this user. */
    public void openForUser(String username) {
        openList("/admin/users?search=" + username);
    }

    public List<String> getColumnHeaders() {
        return texts(By.cssSelector("#users-table th"));
    }

    public List<String> getColumn(String cssClass) {
        return texts(By.cssSelector("#users-body td." + cssClass));
    }

    public List<String> getUsernames() {
        return getColumn("user-username");
    }

    public int getRowCount() {
        return driver.findElements(ROWS).size();
    }

    /** All text in the table body, used for "No users found". */
    public String getTableText() {
        return waitVisible(By.cssSelector("#users-body")).getText().trim();
    }

    private static String rowXpath(String username) {
        return "//tbody[@id='users-body']/tr[td[1][normalize-space(.)=" + xpathLiteral(username) + "]]";
    }

    public String getCell(String username, String cssClass) {
        return waitVisible(By.xpath(rowXpath(username) + "/td[contains(@class,'" + cssClass + "')]")).getText().trim();
    }

    public String getStatus(String username) {
        return getCell(username, "user-status");
    }

    /** Bootstrap uses "text-bg-success" for green and "text-bg-secondary" for grey. */
    public String getBadgeColour(String username) {
        String classes = waitVisible(By.xpath(rowXpath(username) + "//span[contains(@class,'badge')]")).getAttribute("class");
        return classes.contains("text-bg-success") ? "green" : classes.contains("text-bg-secondary") ? "grey" : classes;
    }

    public String getAction(String username) {
        return waitVisible(By.xpath(rowXpath(username) + "//button")).getText().trim();
    }

    /** Every button, link and input in the table rows. */
    public List<String> getAllRowControls() {
        return texts(By.cssSelector("#users-body button, #users-body a, #users-body input, #users-body select"));
    }

    // ---------- Search, filter and paging ----------

    public String getSearchPlaceholder() {
        return waitVisible(SEARCH_BOX).getAttribute("placeholder");
    }

    public void searchWithButton(String text) {
        type(SEARCH_BOX, text);
        andWaitForTable(() -> click(SEARCH_BUTTON));
    }

    public void searchWithEnter(String text) {
        type(SEARCH_BOX, text);
        andWaitForTable(() -> driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER));
    }

    public String getSelectedStatusFilter() {
        return new Select(waitVisible(STATUS_FILTER)).getFirstSelectedOption().getText().trim();
    }

    public void chooseStatusFilter(String status) {
        andWaitForTable(() -> new Select(waitVisible(STATUS_FILTER)).selectByVisibleText(status));
    }

    public String getDateSortDirection() {
        return waitVisible(DATE_HEADER).getAttribute("aria-sort");
    }

    public List<String> getPageButtons() {
        return texts(PAGE_BUTTONS);
    }

    public void clickNext() {
        WebElement next = driver.findElements(PAGE_BUTTONS).stream()
                .filter(button -> button.getText().trim().equals("Next")).findFirst().orElseThrow();
        // The button can be at the very bottom of the window, so scroll to it first.
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block: 'center', behavior: 'instant'})", next);
        andWaitForTable(() -> wait.until(ExpectedConditions.elementToBeClickable(next)).click());
    }

    // ---------- Activate and deactivate ----------

    public void clickDeactivate(String username) {
        click(By.xpath(rowXpath(username) + "//button[contains(@class,'btn-deactivate')]"));
        waitVisible(DIALOG);
    }

    public void clickActivate(String username) {
        andWaitForTable(() -> click(By.xpath(rowXpath(username) + "//button[contains(@class,'btn-activate')]")));
    }

    public boolean isDialogDisplayed() {
        return driver.findElements(DIALOG).stream().anyMatch(WebElement::isDisplayed);
    }

    public String getDialogTitle() {
        return waitVisible(By.id("confirm-title")).getText().trim();
    }

    public String getDialogMessage() {
        return waitVisible(By.cssSelector("[data-testid='confirm-message']")).getText().trim();
    }

    public List<String> getDialogButtons() {
        return texts(By.cssSelector("[data-testid='confirm-dialog'] .modal-footer button"));
    }

    public void clickDialogButton(String text) {
        click(By.xpath("//*[@data-testid='confirm-dialog']//button[normalize-space(.)=" + xpathLiteral(text) + "]"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(DIALOG));
    }

    public void waitForStatus(String username, String status) {
        wait.until(ExpectedConditions.textToBe(
                By.xpath(rowXpath(username) + "/td[contains(@class,'user-status')]"), status));
    }

    public boolean hasAlert() {
        return !driver.findElements(By.cssSelector("[data-testid='page-alert'] .alert")).isEmpty();
    }

    private List<String> texts(By locator) {
        return driver.findElements(locator).stream().map(WebElement::getText).map(String::trim).toList();
    }
}
