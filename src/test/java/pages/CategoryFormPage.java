package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;
import java.util.stream.Collectors;

public class CategoryFormPage extends BasePage {

    private static final By NAME_INPUT = By.xpath("//label[contains(normalize-space(.),'Category Name')]/following::input[1] | //input[@name='name']");
    private static final By PARENT_SELECT = By.xpath("//label[contains(normalize-space(.),'Parent Category')]/following::select[1] | //select[@name='parentId']");
    private static final By SAVE_BUTTON = By.xpath("//button[@type='submit' or normalize-space(.)='Save']");

    public CategoryFormPage(WebDriver driver) {
        super(driver);
    }

    public void openAddPage() {
        openPath("/admin/categories/add");
        waitVisible(NAME_INPUT);
    }

    public void openEditPage(int categoryId) {
        openPath("/admin/categories/edit/" + categoryId);
    }

    public void enterName(String name) {
        type(NAME_INPUT, name);
    }

    public void clickSave() {
        click(SAVE_BUTTON);
    }

    public List<String> getParentDropdownOptions() {
        Select select = new Select(waitVisible(PARENT_SELECT));
        return select.getOptions().stream()
                .map(WebElement::getText)
                .map(String::trim)
                .collect(Collectors.toList());
    }

    public boolean isTextDisplayed(String text) {
        By locator = By.xpath("//*[contains(normalize-space(.), " + xpathLiteral(text) + ")]");
        return waitVisible(locator).isDisplayed();
    }

    public boolean isButtonDisplayed(String buttonText) {
        By locator = By.xpath("//button[normalize-space(.)=" + xpathLiteral(buttonText) + "] | //a[normalize-space(.)=" + xpathLiteral(buttonText) + "]");
        return waitVisible(locator).isDisplayed();
    }
}
