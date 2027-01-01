package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class CatalogPage extends BasePage {

    private static final By SEARCH = By.cssSelector("[data-testid='catalog-search']");
    private static final By SEARCH_BUTTON = By.cssSelector("[data-testid='catalog-search-button']");
    private static final By RESET = By.cssSelector("[data-testid='catalog-reset-button']");
    private static final By CATEGORY = By.cssSelector("[data-testid='catalog-category-filter']");
    private static final By SORT = By.cssSelector("[data-testid='catalog-sort']");
    private static final By SUMMARY = By.cssSelector("[data-testid='list-summary']");
    private static final By EMPTY = By.cssSelector("[data-testid='catalog-empty']");

    public record Card(String name, String link, String category, String price, String badge, String badgeColor,
                       boolean buyEnabled, boolean hasIcon) {
    }

    public CatalogPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        open("");
    }

    public void open(String query) {
        openPath("/client/plants" + query);
        waitForCards(cards -> true);
    }

    // read in one script call so a list refresh can't leave us with stale elements
    @SuppressWarnings("unchecked")
    public List<Card> cards() {
        List<Map<String, Object>> cards = (List<Map<String, Object>>) ((JavascriptExecutor) driver).executeScript("""
                return [...document.querySelectorAll('#plant-grid .plant-card')].map(c => ({
                  name: c.querySelector('a.plant-name').innerText.trim(),
                  link: c.querySelector('a.plant-name').getAttribute('href'),
                  category: c.querySelector('.plant-category').innerText.trim(),
                  price: c.querySelector('.plant-price').innerText.trim(),
                  badge: c.querySelector('.stock-badge').innerText.trim(),
                  badgeColor: getComputedStyle(c.querySelector('.stock-badge')).backgroundColor,
                  buyEnabled: !c.querySelector('.btn-buy').disabled,
                  hasIcon: c.querySelector('.plant-thumb i.bi') !== null
                }))""");
        return cards.stream().map(c -> new Card((String) c.get("name"), (String) c.get("link"),
                (String) c.get("category"), (String) c.get("price"), (String) c.get("badge"),
                (String) c.get("badgeColor"), (Boolean) c.get("buyEnabled"), (Boolean) c.get("hasIcon"))).toList();
    }

    public Card card(String name) {
        return cards().stream().filter(c -> c.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(name + " is not in the catalog"));
    }

    public void waitForCards(Predicate<List<Card>> check) {
        wait.until(d -> !cards().isEmpty() && check.test(cards()));
    }

    /** Waits for exactly these plants in this order. */
    public void waitForNames(List<String> names) {
        wait.withMessage(() -> "Expected " + names + " but the catalog shows "
                        + cards().stream().map(Card::name).toList())
                .until(d -> cards().stream().map(Card::name).toList().equals(names));
    }

    public void waitForSummary(String summary) {
        wait.until(d -> d.findElement(SUMMARY).getText().trim().equals(summary));
    }

    /** True when the summary line is above the cards and the page buttons are below them. */
    public boolean summaryIsAboveAndPagingBelowTheCards() {
        int grid = driver.findElement(By.id("plant-grid")).getLocation().getY();
        int paging = waitVisible(By.cssSelector("#pagination .page-link")).getLocation().getY();
        return driver.findElement(SUMMARY).getLocation().getY() < grid && grid < paging;
    }

    public void search(String text) {
        type(SEARCH, text);
        click(SEARCH_BUTTON);
    }

    public void searchWithEnter(String text) {
        type(SEARCH, text + "\n");
    }

    public String searchText() {
        return waitVisible(SEARCH).getDomProperty("value");
    }

    public void reset() {
        click(RESET);
    }

    public List<String> categoryOptions() {
        return new Select(waitVisible(CATEGORY)).getOptions().stream().map(WebElement::getText).toList();
    }

    public void selectCategory(String option) {
        new Select(waitVisible(CATEGORY)).selectByVisibleText(option);
    }

    public List<String> sortOptions() {
        return new Select(waitVisible(SORT)).getOptions().stream().map(WebElement::getText).toList();
    }

    public String selectedSort() {
        return new Select(waitVisible(SORT)).getFirstSelectedOption().getText();
    }

    public void selectSort(String option) {
        new Select(waitVisible(SORT)).selectByVisibleText(option);
    }

    public String emptyMessage() {
        return waitVisible(EMPTY).getText().trim();
    }

    public void clickPlantName(String name) {
        scrollAndClick(By.xpath("//a[contains(@class,'plant-name')][normalize-space()=" + xpathLiteral(name) + "]"));
    }

    public void clickBuy(String name) {
        scrollAndClick(By.xpath("//button[@aria-label=" + xpathLiteral("Buy " + name) + "]"));
    }

    public void goToPage(int number) {
        scrollAndClick(By.cssSelector("#pagination button[aria-label='Page " + number + "']"));
    }

    // the page scrolls smoothly by default, so an instant scroll is needed before clicking
    private void scrollAndClick(By locator) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'})", waitVisible(locator));
        click(locator);
    }
}
