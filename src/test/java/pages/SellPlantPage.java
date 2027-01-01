package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

public class SellPlantPage extends BasePage {

    private static final By PLANT = By.id("plantId");
    private static final By QUANTITY = By.id("quantity");
    private static final By SELL = By.id("sell-button");

    public SellPlantPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/admin/sales/new");
        waitForPlants();
    }

    // the plants load after the page does
    public void waitForPlants() {
        wait.ignoring(StaleElementReferenceException.class).until(d -> plantOptions().size() > 1);
    }

    public void waitUntilNotListed(String name) {
        wait.ignoring(StaleElementReferenceException.class)
                .until(d -> plantOptions().stream().noneMatch(o -> o.startsWith(name + " (")));
    }

    public List<String> plantOptions() {
        return new Select(waitVisible(PLANT)).getOptions().stream().map(WebElement::getText).toList();
    }

    public void selectPlant(String name) {
        String option = plantOptions().stream()
                .filter(text -> text.startsWith(name + " ("))
                .findFirst()
                .orElseThrow(() -> new AssertionError(name + " is not in the dropdown"));
        new Select(waitVisible(PLANT)).selectByVisibleText(option);
    }

    public void enterQuantity(String quantity) {
        type(QUANTITY, quantity);
    }

    public void clickSell() {
        click(SELL);
    }

    public void waitForSummary(String summary) {
        wait.until(d -> d.findElement(By.id("sale-summary")).getText().replaceAll("\\s+", " ").trim().equals(summary));
    }

    public void waitForError(String field, String message) {
        String id = field.equals("Plant") ? "plantId-error" : "quantity-error";
        wait.until(d -> d.findElement(By.id(id)).getText().trim().equals(message));
    }
}
