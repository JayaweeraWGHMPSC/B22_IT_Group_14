package pages;

import config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

/**
 * Common explicit-wait helpers for all Selenium Page Objects.
 * Never uses Thread.sleep().
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(ConfigReader.getInt("explicit.wait.seconds")));
    }

    protected WebElement waitVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void type(By locator, String text) {
        WebElement element = waitVisible(locator);
        element.clear();
        element.sendKeys(text);
    }

    protected void click(By locator) {
        waitClickable(locator).click();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public void waitForUrlContains(String urlPart) {
        wait.until(ExpectedConditions.urlContains(urlPart));
    }

    public void waitForUrlContainsExcluding(String requiredPart, String excludedPart) {
        wait.until(d -> {
            String url = d.getCurrentUrl();
            return url != null && url.contains(requiredPart) && !url.contains(excludedPart);
        });
    }

    public void openPath(String path) {
        driver.get(ConfigReader.baseUrl() + path);
    }

    public String getAdminHeaderBrandText() {
        // Target the specific brand link/title element (not the entire <header> containing username and Logout).
        By brandLocator = By.xpath(
                "//header//a[contains(., 'App') and contains(., 'Admin')]"
                        + " | //nav//a[contains(., 'App') and contains(., 'Admin')]"
                        + " | //header//span[contains(., 'App') and contains(., 'Admin') and not(.//button)]"
                        + " | //nav//span[contains(., 'App') and contains(., 'Admin') and not(.//button)]"
        );
        return waitVisible(brandLocator).getText().replaceAll("\\s+", " ").trim();
    }

    public String waitForAlertMessage(String expectedText) {
        By alertLocator = By.xpath("//*[contains(@class,'alert') or @role='alert' or @role='status'][contains(normalize-space(.), " + xpathLiteral(expectedText) + ")]");
        return waitVisible(alertLocator).getText().trim();
    }

    protected static String xpathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        String[] parts = value.split("'");
        StringBuilder sb = new StringBuilder("concat(");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(", \"'\", ");
            }
            sb.append("'").append(parts[i]).append("'");
        }
        return sb.append(")").toString();
    }
}
