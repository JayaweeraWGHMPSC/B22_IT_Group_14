package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.function.Predicate;

public class SalesListPage extends BasePage {

    public record Row(String plant, String quantity, String total, String date, String customer) {
    }

    public SalesListPage(WebDriver driver) {
        super(driver);
    }

    private static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    public void open() {
        open("");
    }

    public void open(String query) {
        openPath("/admin/sales" + query);
        waitVisible(testId("sales-table"));
    }

    // read in one script call so a table refresh can't leave us with stale elements
    @SuppressWarnings("unchecked")
    public List<Row> rows() {
        List<List<String>> cells = (List<List<String>>) ((JavascriptExecutor) driver).executeScript(
                "return [...document.querySelectorAll('#sales-body tr')].filter(r => r.querySelector('.sale-plant'))"
                        + ".map(r => [...r.cells].slice(0, 5).map(c => c.innerText.trim()))");
        return cells.stream().map(c -> new Row(c.get(0), c.get(1), c.get(2), c.get(3), c.get(4))).toList();
    }

    public void waitForAllRows(Predicate<Row> check) {
        wait.until(d -> !rows().isEmpty() && rows().stream().allMatch(check));
    }

    public void waitForRowCount(int count) {
        wait.until(d -> rows().size() == count);
    }

    public void waitForText(String testId, String text) {
        wait.until(d -> d.findElement(testId(testId)).getText().trim().equals(text));
    }

    public void waitForTableText(String text) {
        wait.until(d -> d.findElement(testId("sales-table")).getText().contains(text));
    }

    public List<String> headers() {
        return driver.findElements(By.cssSelector("#sales-table thead th")).stream()
                .map(th -> th.getText().trim()).toList();
    }

    public String searchPlaceholder() {
        return waitVisible(testId("sale-search")).getDomAttribute("placeholder");
    }

    public void search(String text) {
        type(testId("sale-search"), text);
        click(testId("sale-search-button"));
    }

    public void searchWithEnter(String text) {
        type(testId("sale-search"), text + "\n");
    }

    public String customerType() {
        return new Select(waitVisible(testId("sale-customer-type"))).getFirstSelectedOption().getText();
    }

    public void selectCustomerType(String type) {
        new Select(waitVisible(testId("sale-customer-type"))).selectByVisibleText(type);
    }

    // typing into a date input depends on the browser locale, so set the value directly
    public void setDate(String testId, String isoDate) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change', {bubbles: true}))",
                waitVisible(testId(testId)), isoDate);
    }

    public void clickSearch() {
        click(testId("sale-search-button"));
    }

    public void goToPage(int number) {
        scrollAndClick(By.cssSelector("button[aria-label='Page " + number + "']"));
    }

    public void clickDelete(String plantName) {
        scrollAndClick(By.xpath("//tbody//tr[td[normalize-space()=" + xpathLiteral(plantName) + "]]//button"));
    }

    public String confirmMessage() {
        return waitVisible(testId("confirm-message")).getText().trim();
    }

    public void cancelDelete() {
        click(testId("confirm-cancel"));
        wait.until(d -> d.findElements(By.cssSelector(".modal.show")).isEmpty());
    }

    public void confirmDelete() {
        click(testId("confirm-ok"));
    }

    private void scrollAndClick(By locator) {
        WebElement element = waitVisible(locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center', behavior: 'instant'})", element);
        click(locator);
    }
}
