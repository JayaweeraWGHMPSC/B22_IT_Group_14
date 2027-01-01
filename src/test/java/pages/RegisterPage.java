package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chromium.HasCdp;

import java.util.List;
import java.util.Map;

/** Client App registration page. Fields are named as in the API: fullName, email, username, password, confirmPassword. */
public class RegisterPage extends BasePage {

    public static final List<String> FIELDS = List.of("fullName", "email", "username", "password", "confirmPassword");

    private static final By REGISTER_BUTTON = By.xpath("//form//button[@type='submit' or normalize-space(.)='Register']");
    // the header has its own logo and name, so these look only at the page below it
    private static final By PAGE_LOGO = By.xpath("//*[self::img or local-name()='svg' or contains(@data-testid,'logo')][not(ancestor::header)]");
    private static final By PAGE_BRAND = By.xpath("//*[not(*)][normalize-space(.)='QA Training App'][not(ancestor::header)][not(ancestor::head)]");
    private static final By LOGIN_LINK = By.xpath("//a[normalize-space(.)='Log in'][not(ancestor::header)]");

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    private static By input(String field) {
        return By.cssSelector("form input#" + field + ", form input[name='" + field + "']");
    }

    private static By error(String field) {
        return By.cssSelector("#" + field + "-error, [data-testid='" + field + "-error']");
    }

    public void open() {
        openPath("/client/register");
        waitVisible(input("fullName"));
    }

    // ---------- Form ----------

    public void fill(Map<String, String> form) {
        for (String field : FIELDS) {
            type(input(field), form.get(field));
        }
    }

    public void typeInto(String field, String text) {
        type(input(field), text);
    }

    /** ChromeDriver's sendKeys rejects emoji, so Chrome inserts the text itself, like an emoji picker does. */
    public void insertInto(String field, String text) {
        WebElement element = waitVisible(input(field));
        element.clear();
        element.click();
        ((HasCdp) driver).executeCdpCommand("Input.insertText", Map.of("text", text));
    }

    public void clickRegister() {
        // the page scrolls smoothly by default, so an instant scroll is needed before clicking
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'})", waitVisible(REGISTER_BUTTON));
        click(REGISTER_BUTTON);
    }

    public String value(String field) {
        return waitVisible(input(field)).getDomProperty("value");
    }

    /** "password" means the browser shows dots instead of the text. */
    public String inputType(String field) {
        return waitVisible(input(field)).getDomProperty("type");
    }

    // ---------- Messages ----------

    /** Waits for the exact text, so a second message in the same place makes this fail. */
    public void waitForError(String field, String message) {
        wait.withMessage(() -> "Expected \"" + message + "\" below " + field + " but got \"" + errorText(field) + "\"")
                .ignoring(StaleElementReferenceException.class)
                .until(d -> errorText(field).equals(message));
    }

    /** On failure the message lists what the form showed instead. */
    public void waitForLoginPage() {
        wait.withMessage(() -> "Registration did not succeed. Messages shown: "
                        + FIELDS.stream().map(this::errorText).filter(text -> !text.isEmpty()).toList())
                .until(d -> d.getCurrentUrl().contains("/client/login"));
    }

    public String errorText(String field) {
        return driver.findElements(error(field)).stream().filter(WebElement::isDisplayed)
                .map(element -> element.getText().trim()).reduce("", (a, b) -> (a + " " + b).trim());
    }

    public boolean isErrorRed(String field) {
        String[] rgb = driver.findElement(error(field)).getCssValue("color").replaceAll("[^\\d,]", "").split(",");
        int red = Integer.parseInt(rgb[0]);
        return red > 150 && red > 2 * Integer.parseInt(rgb[1]) && red > 2 * Integer.parseInt(rgb[2]);
    }

    public boolean isErrorBelowField(String field) {
        return top(driver.findElement(error(field))) >= bottom(driver.findElement(input(field)));
    }

    /** Calls made to the registration API since the page was opened. */
    public long registrationRequestCount() {
        return (Long) ((JavascriptExecutor) driver).executeScript(
                "return performance.getEntriesByType('resource').filter(e => e.name.includes('/auth/register')).length");
    }

    // ---------- Page content ----------

    public boolean isLogoShown() {
        return waitVisible(PAGE_LOGO).isDisplayed();
    }

    public boolean isBrandShown() {
        return waitVisible(PAGE_BRAND).isDisplayed();
    }

    public boolean isTitleShown(String title) {
        return waitVisible(By.xpath("//*[self::h1 or self::h2][normalize-space(.)=" + xpathLiteral(title) + "]")).isDisplayed();
    }

    /** Label text including a "*" that is added by CSS, for example "Full Name *". */
    public String label(String field) {
        return ((String) ((JavascriptExecutor) driver).executeScript("""
                const input = arguments[0];
                const label = input.labels[0];
                if (!label) return '';
                const star = [label, ...label.querySelectorAll('*')]
                    .map(e => getComputedStyle(e, '::after').content).some(c => c.includes('*'));
                return label.textContent + (star ? ' *' : '');
                """, waitVisible(input(field)))).replaceAll("\\s+", " ").trim();
    }

    /** True when the hint is shown between this field and the next one. */
    public boolean isHintBelow(String hint, String field) {
        WebElement text = waitVisible(By.xpath("//*[not(*)][normalize-space(.)=" + xpathLiteral(hint) + "]"));
        String next = FIELDS.get(FIELDS.indexOf(field) + 1);
        return top(text) >= bottom(driver.findElement(input(field))) && bottom(text) <= top(driver.findElement(input(next)));
    }

    public String registerButtonText() {
        return waitVisible(REGISTER_BUTTON).getText().trim();
    }

    public String loginLinkTarget() {
        return waitVisible(LOGIN_LINK).getDomProperty("href");
    }

    /** The whole sentence around the link: "Already have an account? Log in". */
    public String loginLinkSentence() {
        return waitVisible(LOGIN_LINK).findElement(By.xpath("..")).getText().replaceAll("\\s+", " ").trim();
    }

    private static int top(WebElement element) {
        return element.getRect().getY();
    }

    private static int bottom(WebElement element) {
        return element.getRect().getY() + element.getRect().getHeight();
    }
}
