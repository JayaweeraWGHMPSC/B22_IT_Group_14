package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class BuyPlantPage extends BasePage {

    private static final By TITLE = By.cssSelector("h1[data-testid='page-title']");
    private static final By CARD = By.cssSelector("[data-testid='buy-card']");
    private static final By NAME = By.cssSelector("[data-testid='buy-plant-name']");
    private static final By QUANTITY = By.cssSelector("[data-testid='buy-quantity']");
    private static final By TOTAL = By.cssSelector("[data-testid='buy-total-price']");
    private static final By AVAILABLE = By.cssSelector("[data-testid='buy-available-stock']");
    private static final By CONFIRM = By.cssSelector("[data-testid='confirm-purchase']");
    private static final By CANCEL = By.cssSelector("[data-testid='cancel-purchase']");
    // searched inside the card, so the banner must be in the card and not above it
    private static final By OUT_OF_STOCK = By.cssSelector("[data-testid='buy-card'] [data-testid='out-of-stock-message']");
    private static final By NOT_FOUND = By.cssSelector("[data-testid='not-found-message']");
    private static final By BACK = By.cssSelector("[data-testid='plant-not-found'] [data-testid='back-to-catalog']");

    public BuyPlantPage(WebDriver driver) {
        super(driver);
    }

    public void open(int plantId) {
        openPath("/client/plants/" + plantId + "/buy");
        waitVisible(CARD);
    }

    public String title() {
        return waitVisible(TITLE).getText().trim();
    }

    public String plantName() {
        return waitVisible(NAME).getText().trim();
    }

    /** The value shown next to a label such as "Unit Price" or "Available Stock". */
    public String fact(String label) {
        return waitVisible(By.xpath("//div[@class='fact'][dt[normalize-space()=" + xpathLiteral(label) + "]]/dd"))
                .getText().trim();
    }

    public String quantity() {
        return waitVisible(QUANTITY).getDomProperty("value");
    }

    public void waitForTotal(String total) {
        wait.withMessage(() -> "Expected total " + total + " but got " + driver.findElement(TOTAL).getText())
                .until(d -> d.findElement(TOTAL).getText().trim().equals(total));
    }

    public void waitForAvailableStock(String stock) {
        wait.until(d -> d.findElement(AVAILABLE).getText().trim().equals(stock));
    }

    public String confirmText() {
        return waitVisible(CONFIRM).getText().trim();
    }

    public boolean isConfirmEnabled() {
        return waitVisible(CONFIRM).isEnabled();
    }

    public void clickConfirm() {
        click(CONFIRM);
    }

    public String cancelText() {
        return waitVisible(CANCEL).getText().trim();
    }

    public void clickCancel() {
        click(CANCEL);
    }

    public String outOfStockMessage() {
        return waitVisible(OUT_OF_STOCK).getText().trim();
    }

    public String outOfStockColor() {
        return waitVisible(OUT_OF_STOCK).getCssValue("background-color");
    }

    public String notFoundMessage() {
        return waitVisible(NOT_FOUND).getText().trim();
    }

    public String backButtonText() {
        return waitVisible(BACK).getText().trim();
    }

    public boolean isCardShown() {
        return driver.findElement(CARD).isDisplayed();
    }
}
