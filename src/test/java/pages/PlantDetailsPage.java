package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class PlantDetailsPage extends BasePage {

    private static final By CARD = By.cssSelector("[data-testid='plant-details']");
    private static final By ICON = By.cssSelector("[data-testid='plant-details'] .plant-thumb-lg i.bi");
    private static final By NAME = By.cssSelector("h1[data-testid='plant-name']");
    private static final By CATEGORY = By.cssSelector("[data-testid='plant-category']");
    private static final By BUY = By.cssSelector("[data-testid='buy-button']");
    private static final By BACK = By.cssSelector("[data-testid='back-to-catalog']");

    public PlantDetailsPage(WebDriver driver) {
        super(driver);
    }

    public void waitUntilShown() {
        waitVisible(CARD);
    }

    public boolean isIconShown() {
        return waitVisible(ICON).isDisplayed();
    }

    public String heading() {
        return waitVisible(NAME).getText().trim();
    }

    public String category() {
        return waitVisible(CATEGORY).getText().trim();
    }

    /** The value shown next to a label such as "Price" or "Availability". */
    public String fact(String label) {
        return waitVisible(By.xpath("//div[@class='fact'][dt[normalize-space()=" + xpathLiteral(label) + "]]/dd"))
                .getText().trim();
    }

    public boolean isBuyEnabled() {
        return waitVisible(BUY).isEnabled();
    }

    public String tabTitle() {
        return driver.getTitle();
    }

    public void clickBackToCatalog() {
        click(BACK);
    }
}
