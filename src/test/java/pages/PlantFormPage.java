package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

/** Admin Add Plant and Edit Plant pages. */
public class PlantFormPage extends BasePage {

    private static final By NAME = By.id("name");
    private static final By CATEGORY = By.id("categoryId");

    public PlantFormPage(WebDriver driver) {
        super(driver);
    }

    public void openAdd() {
        openPath("/admin/plants/add");
        waitUntilLoaded();
    }

    public void openEdit(int id) {
        openPath("/admin/plants/edit/" + id);
    }

    // the form stays hidden until the categories (and the plant) have loaded
    public void waitUntilLoaded() {
        waitVisible(NAME);
    }

    public boolean isFormDisplayed() {
        return driver.findElement(NAME).isDisplayed();
    }

    /** Field names are Name, Category, Price and Quantity, as in the SRS. */
    private static By input(String field) {
        return field.equals("Category") ? CATEGORY : By.id(field.toLowerCase());
    }

    public void enter(String field, String text) {
        type(input(field), text);
    }

    public String value(String field) {
        return waitVisible(input(field)).getDomProperty("value");
    }

    public void selectCategory(String name) {
        new Select(waitVisible(CATEGORY)).selectByVisibleText(name);
    }

    public List<String> categoryOptions() {
        return new Select(waitVisible(CATEGORY)).getOptions().stream().map(o -> o.getText().trim()).toList();
    }

    public List<String> categoryGroup(String mainCategory) {
        return driver.findElements(By.xpath("//select[@id='categoryId']/optgroup[@label=" + xpathLiteral(mainCategory)
                + "]/option")).stream().map(o -> o.getText().trim()).toList();
    }

    public void clickSave() {
        click(By.id("save-button"));
    }

    public void clickCancel() {
        click(By.cssSelector("[data-testid='plant-cancel']"));
    }

    public void clickBackToPlants() {
        click(By.cssSelector("[data-testid='back-to-plants']"));
    }

    /** Waits for the message, then tells whether it is red and below its field. */
    public boolean showsRedErrorBelow(String field, String message) {
        By error = By.id((field.equals("Category") ? "categoryId" : field.toLowerCase()) + "-error");
        // the elements disappear when the app wrongly accepts the value and leaves the form
        wait.ignoring(NoSuchElementException.class, StaleElementReferenceException.class)
                .withMessage(() -> field + " should show '" + message + "'. Page: " + driver.getCurrentUrl())
                .until(d -> d.findElement(error).getText().trim().equals(message));
        WebElement box = driver.findElement(input(field));
        WebElement text = driver.findElement(error);
        boolean below = text.getLocation().getY() >= box.getLocation().getY() + box.getSize().getHeight();
        String[] rgb = text.getCssValue("color").replaceAll("[^0-9,.]", "").split(",");
        boolean red = Double.parseDouble(rgb[0]) > 150
                && Double.parseDouble(rgb[1]) < 100 && Double.parseDouble(rgb[2]) < 100;
        return below && red;
    }
}
