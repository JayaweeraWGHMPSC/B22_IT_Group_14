package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.List;
import java.util.function.Predicate;

public class MyPurchasesPage extends BasePage {

    private static final By TITLE = By.cssSelector("h1[data-testid='page-title']");
    private static final By EMPTY = By.cssSelector("[data-testid='purchases-empty']");
    private static final By BROWSE = By.cssSelector("[data-testid='browse-plants']");

    /** utcDate is the exact time from the cell's tooltip; the cell text only shows minutes. */
    public record Row(String plant, String quantity, String unitPrice, String total, String utcDate) {
    }

    public MyPurchasesPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/client/purchases");
        waitForRows(rows -> !rows.isEmpty());
    }

    public void openEmpty() {
        openPath("/client/purchases");
        waitVisible(EMPTY);
    }

    public String title() {
        return waitVisible(TITLE).getText().trim();
    }

    // read in one script call so a table refresh can't leave us with stale elements
    @SuppressWarnings("unchecked")
    public List<Row> rows() {
        List<List<String>> cells = (List<List<String>>) ((JavascriptExecutor) driver).executeScript("""
                return [...document.querySelectorAll('#purchases-body tr')].filter(r => r.querySelector('.purchase-plant'))
                  .map(r => [...[...r.cells].slice(0, 4).map(c => c.innerText.trim()), r.cells[4].title])""");
        return cells.stream().map(c -> new Row(c.get(0), c.get(1), c.get(2), c.get(3), c.get(4))).toList();
    }

    public void waitForRows(Predicate<List<Row>> check) {
        wait.withMessage(() -> "My Purchases shows " + rows()).until(d -> check.test(rows()));
    }

    public List<String> headers() {
        return driver.findElements(By.cssSelector("#purchases-table thead th")).stream()
                .map(th -> th.getText().trim()).toList();
    }

    /** Headers that can be clicked to sort. */
    public List<String> sortableHeaders() {
        return driver.findElements(By.cssSelector("#purchases-table thead th button")).stream()
                .map(b -> b.getText().trim()).toList();
    }

    public void clickHeader(String header) {
        click(By.xpath("//table[@id='purchases-table']//th//button[normalize-space()=" + xpathLiteral(header) + "]"));
    }

    /** Anything in the rows that could change a purchase. */
    public int actionCount() {
        return driver.findElements(By.cssSelector("#purchases-body button, #purchases-body input, "
                + "#purchases-body a:not(.plant-link)")).size();
    }

    public void clickPlant(String name) {
        click(By.xpath("//tbody[@id='purchases-body']//a[normalize-space()=" + xpathLiteral(name) + "]"));
    }

    public String emptyMessage() {
        return waitVisible(EMPTY).getText().trim();
    }

    public String browseButtonText() {
        return waitVisible(BROWSE).getText().trim();
    }

    public void clickBrowse() {
        click(BROWSE);
    }
}
