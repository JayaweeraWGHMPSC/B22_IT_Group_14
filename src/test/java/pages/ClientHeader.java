package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import java.util.List;

/** The top navigation bar shown on every Client App page. */
public class ClientHeader extends BasePage {

    private static final By HEADER = By.cssSelector("header.client-navbar");
    private static final By BRAND = By.cssSelector("header.client-navbar .navbar-brand");
    private static final By LOGO = By.cssSelector("[data-testid='brand-logo']");
    private static final By USERNAME = By.cssSelector("[data-testid='header-username']");
    private static final By LINKS = By.cssSelector("#client-menu a, #client-menu button");
    private static final By ACTIVE_LINKS = By.cssSelector("#client-menu [aria-current='page']");

    public ClientHeader(WebDriver driver) {
        super(driver);
    }

    public void waitUntilShown() {
        waitVisible(HEADER);
    }

    public String backgroundColor() {
        return waitVisible(HEADER).getCssValue("background-color");
    }

    public boolean isLogoShown() {
        return waitVisible(LOGO).isDisplayed();
    }

    public String brandText() {
        return waitVisible(BRAND).getText().trim();
    }

    public String username() {
        return waitVisible(USERNAME).getText().trim();
    }

    /** The links and buttons on the bar, left to right. */
    public List<String> links() {
        waitUntilShown();
        return driver.findElements(LINKS).stream().map(e -> e.getText().trim()).toList();
    }

    public List<String> highlightedLinks() {
        waitUntilShown();
        return driver.findElements(ACTIVE_LINKS).stream().map(e -> e.getText().trim()).toList();
    }

    public void clickBrand() {
        click(BRAND);
    }

    public void clickLogout() {
        click(By.cssSelector("[data-testid='header-logout']"));
    }

    public void clickLink(String text) {
        click(By.xpath("//*[@id='client-menu']//a[normalize-space()=" + xpathLiteral(text) + "]"));
    }
}
