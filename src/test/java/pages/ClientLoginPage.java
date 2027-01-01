package pages;

import config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ClientLoginPage extends BasePage {

    private static final By USERNAME_INPUT = By.cssSelector("input[name='username'], input#username, input[type='text']");
    private static final By PASSWORD_INPUT = By.cssSelector("input[name='password'], input#password, input[type='password']");
    private static final By LOGIN_BUTTON = By.xpath("//button[@type='submit' or normalize-space(.)='Login']");

    public ClientLoginPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        openPath("/client/login");
        waitVisible(USERNAME_INPUT);
    }

    public void loginAsDefaultClient() {
        open();
        login(ConfigReader.clientUsername(), ConfigReader.clientPassword());
        waitForUrlContains("/client/plants");
    }

    /** Logs in on the page that is already open, so a redirect back to another page can be checked. */
    public void login(String username, String password) {
        type(USERNAME_INPUT, username);
        type(PASSWORD_INPUT, password);
        click(LOGIN_BUTTON);
    }

    public boolean isAlertAboveForm() {
        int alertTop = waitVisible(By.cssSelector(".alert, [role='alert'], [role='status']")).getRect().getY();
        return alertTop < waitVisible(USERNAME_INPUT).getRect().getY();
    }
}
