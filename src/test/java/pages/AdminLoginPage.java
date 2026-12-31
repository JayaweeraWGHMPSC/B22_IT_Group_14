package pages;

import config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class AdminLoginPage extends BasePage {

    private static final By USERNAME_INPUT = By.cssSelector("input[name='username'], input#username, input[type='text']");
    private static final By PASSWORD_INPUT = By.cssSelector("input[name='password'], input#password, input[type='password']");
    private static final By LOGIN_BUTTON = By.xpath("//button[@type='submit' or normalize-space(.)='Login']");

    public AdminLoginPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/admin/login");
        waitVisible(USERNAME_INPUT);
    }

    public void loginAsDefaultAdmin() {
        open();
        type(USERNAME_INPUT, ConfigReader.adminUsername());
        type(PASSWORD_INPUT, ConfigReader.adminPassword());
        click(LOGIN_BUTTON);
        waitForUrlContains("/admin/dashboard");
    }
}
