package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.math.BigDecimal;
import java.util.List;

/** Admin Dashboard: summary cards, top bar and left navigation panel. */
public class DashboardPage extends BasePage {

    private static final By MENU_ITEMS = By.cssSelector("#admin-menu a");
    private static final By ACTIVE_MENU_ITEM = By.cssSelector("#admin-menu a.active");
    private static final By USERNAME = By.cssSelector("[data-testid='nav-username']");
    private static final By LOGOUT_BUTTON = By.cssSelector("[data-testid='nav-logout']");
    private static final By LOGO = By.cssSelector("[data-testid='brand-logo']");

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/admin/dashboard");
        waitUntilLoaded();
    }

    /** The values show "…" until the summary has loaded. */
    public void waitUntilLoaded() {
        wait.until(ExpectedConditions.not(ExpectedConditions.textToBe(stat("total-users"), "…")));
    }

    private static By stat(String name) {
        return By.cssSelector("[data-testid='dashboard-" + name + "']");
    }

    /** name examples: "total-plants", "low-stock", "total-revenue". */
    public String getStatText(String name) {
        return waitVisible(stat(name)).getText().trim();
    }

    public int getCount(String name) {
        return Integer.parseInt(getStatText(name).replace(",", ""));
    }

    public BigDecimal getRevenue() {
        return new BigDecimal(getStatText("total-revenue").replace(",", ""));
    }

    public List<String> getCardTitles() {
        return texts(By.cssSelector("#dashboard-cards .card-title"));
    }

    /** Labels inside one card, for example "Total plants" and "Low stock". */
    public List<String> getCardLabels(String cardTitle) {
        return texts(By.xpath("//section[.//h2[normalize-space(.)=" + xpathLiteral(cardTitle) + "]]//dt"));
    }

    public void clickCardLink(String linkText) {
        By link = By.xpath("//a[contains(@class,'card-link')][contains(normalize-space(.)," + xpathLiteral(linkText) + ")]");
        click(link);
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/admin/dashboard")));
    }

    public String getHighlightedMenuItem() {
        return waitVisible(ACTIVE_MENU_ITEM).getText().trim();
    }

    public List<String> getMenuItems() {
        return texts(MENU_ITEMS);
    }

    public boolean everyMenuItemHasAnIcon() {
        return driver.findElements(MENU_ITEMS).stream().noneMatch(item -> item.findElements(By.tagName("i")).isEmpty());
    }

    public String getLoggedInUsername() {
        return waitVisible(USERNAME).getText().trim();
    }

    public boolean isLogoDisplayed() {
        return waitVisible(LOGO).isDisplayed();
    }

    public String getLogoutText() {
        return waitVisible(LOGOUT_BUTTON).getText().trim();
    }

    public String getTabTitle() {
        return driver.getTitle();
    }

    private List<String> texts(By locator) {
        waitVisible(locator);
        return driver.findElements(locator).stream().map(WebElement::getText).map(String::trim).toList();
    }
}
