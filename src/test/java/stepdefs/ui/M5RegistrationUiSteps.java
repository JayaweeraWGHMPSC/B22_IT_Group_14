package stepdefs.ui;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.ClientLoginPage;
import pages.RegisterPage;
import pages.UsersPage;
import stepdefs.api.M5RegistrationApiSteps;
import support.DriverFactory;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UI steps for M5 (Registration). Login, redirect and alert steps are shared from M2, header steps from M6.
 * Every submit opens a fresh page, so a message from an earlier submit can never pass a later check.
 */
public class M5RegistrationUiSteps {

    private static final Map<String, String> FIELD_BY_LABEL = Map.of(
            "Full Name", "fullName",
            "Email", "email",
            "Username", "username",
            "Password", "password",
            "Confirm Password", "confirmPassword");

    private final M5RegistrationApiSteps data;
    private Map<String, String> lastForm;
    private String registrationDate;

    public M5RegistrationUiSteps(M5RegistrationApiSteps data) {
        this.data = data;
    }

    private static RegisterPage page() {
        return new RegisterPage(DriverFactory.getDriver());
    }

    private static UsersPage users() {
        return new UsersPage(DriverFactory.getDriver());
    }

    private static String field(String label) {
        String field = FIELD_BY_LABEL.get(label);
        assertNotNull(field, "Unknown field label: " + label);
        return field;
    }

    private void submit(Map<String, String> form) {
        lastForm = form;
        page().open();
        page().fill(form);
        page().clickRegister();
    }

    // ---------- Page content ----------

    @When("I open the registration page")
    public void iOpenTheRegistrationPage() {
        page().open();
    }

    @Then("the registration page should show the logo, {string} and the title {string}")
    public void pageShowsLogoAndTitle(String brand, String title) {
        assertTrue(page().isLogoShown(), "Logo is not displayed");
        assertTrue(page().isBrandShown(), brand + " is not displayed on the page");
        assertTrue(page().isTitleShown(title), title + " is not displayed");
    }

    @Then("the fields {string} should be marked as mandatory")
    public void fieldsAreMandatory(String labels) {
        for (String label : labels.split(", ")) {
            assertEquals(label + " *", page().label(field(label)).replaceAll("\\s*\\*", " *"), "Label");
        }
    }

    @Then("the hint {string} should be below {string}")
    public void hintIsBelow(String hint, String label) {
        assertTrue(page().isHintBelow(hint, field(label)), "The hint is not directly below " + label);
    }

    @Then("the registration page should have a {string} button and the link {string}")
    public void pageHasButtonAndLink(String button, String sentence) {
        assertEquals(button, page().registerButtonText());
        assertEquals(sentence, page().loginLinkSentence());
        assertTrue(page().loginLinkTarget().endsWith("/client/login"), "Link opens " + page().loginLinkTarget());
    }

    // ---------- Submit ----------

    @When("I submit the registration form with valid data")
    public void iSubmitValidData() {
        submit(M5RegistrationApiSteps.validForm());
        registrationDate = todayInSriLanka();
    }

    @When("I submit the empty registration form")
    public void iSubmitTheEmptyForm() {
        page().open();
        page().clickRegister();
    }

    @When("I submit the registration form with {string} set to {string}")
    public void iSubmitWith(String label, String value) {
        submit(M5RegistrationApiSteps.validFormWith(field(label), value));
    }

    @When("I submit the registration form with a {int}-character {string}")
    public void iSubmitWithLength(int length, String label) {
        String value = M5RegistrationApiSteps.valueOfLength(field(label), length);
        assertEquals(length, value.length(), "Test data length");
        submit(M5RegistrationApiSteps.validFormWith(field(label), value));
    }

    /** Every emoji is one character for the user, but two UTF-16 units in Java and JavaScript. */
    @When("I submit the registration form with a Full Name of {int} emoji")
    public void iSubmitWithEmojiName(int count) {
        String name = "\uD83C\uDF31".repeat(count);
        lastForm = M5RegistrationApiSteps.validForm();
        page().open();
        page().fill(lastForm);
        page().insertInto("fullName", name);
        assertEquals(name, page().value("fullName"), "Typed Full Name");
        page().clickRegister();
    }

    @When("I submit the registration form with the {word} of Client {string}")
    public void iSubmitWithValueOfClient(String field, String key) {
        submit(M5RegistrationApiSteps.validFormWith(field, data.valueOfClient(field, key)));
    }

    @When("I submit the registration form with the {word} of Client {string} in upper case")
    public void iSubmitWithUpperCaseValueOfClient(String field, String key) {
        submit(M5RegistrationApiSteps.validFormWith(field, data.valueOfClient(field, key).toUpperCase(Locale.ROOT)));
    }

    @When("I submit the registration form with a {int}-character email without an @ and:")
    public void iSubmitWithManyErrors(int emailLength, DataTable table) {
        Map<String, String> form = new HashMap<>();
        table.asMap().forEach((label, value) -> form.put(field(label), value == null ? "" : value));
        String start = M5RegistrationApiSteps.unique(12);
        form.put("email", start + "a".repeat(emailLength - start.length()));
        submit(form);
    }

    @When("I submit the registration form with spaces around Full Name, Email and Username")
    public void iSubmitPaddedValues() {
        Map<String, String> padded = M5RegistrationApiSteps.validForm();
        for (String field : new String[]{"fullName", "email", "username"}) {
            padded.put(field, "  " + padded.get(field) + "  ");
        }
        submit(padded);
        // from here on the account is looked up by its trimmed values
        lastForm = new HashMap<>(padded);
        lastForm.replaceAll((field, value) -> value.trim());
    }

    // ---------- Result ----------

    @Then("the registration should succeed")
    public void registrationSucceeds() {
        page().waitForLoginPage();
        page().waitForAlertMessage("Registration successful. Please log in.");
    }

    @Then("the message should be above the login form")
    public void messageIsAboveLoginForm() {
        assertTrue(new ClientLoginPage(DriverFactory.getDriver()).isAlertAboveForm(), "The message is not above the form");
    }

    @Then("the message below {string} should be {string}")
    public void messageBelowFieldIs(String label, String message) {
        page().waitForError(field(label), message);
        assertTrue(page().isErrorBelowField(field(label)), "The message is not below " + label);
    }

    /** Checks the whole text of each message, so an extra message below a field also fails. */
    @Then("the registration form should show only these messages in red:")
    public void formShowsOnlyTheseMessages(DataTable table) {
        Map<String, String> messages = table.asMap();
        messages.forEach(this::messageBelowFieldIs);
        messages.keySet().forEach(label ->
                assertTrue(page().isErrorRed(field(label)), "The message below " + label + " is not red"));
    }

    @Then("no registration request should have been sent")
    public void noRequestSent() {
        assertEquals(0, page().registrationRequestCount(), "Requests to the registration API");
    }

    @Then("no account should exist for the submitted data")
    public void noAccountExists() {
        assertFalse(M5RegistrationApiSteps.accountExists(lastForm), "An account was created");
    }

    @Then("the account should be saved without the spaces")
    public void accountIsSavedTrimmed() {
        Map<String, Object> account = M5RegistrationApiSteps.findAccount(lastForm);
        assertNotNull(account, "No account found for " + lastForm.get("username"));
        for (String field : new String[]{"fullName", "email", "username"}) {
            assertEquals(lastForm.get(field), account.get(field), field);
        }
    }

    @When("I log in with the registered account")
    public void iLogInWithTheRegisteredAccount() {
        new ClientLoginPage(DriverFactory.getDriver()).login(lastForm.get("username"), lastForm.get("password"));
    }

    @Then("typing {string} into {string} should show masked characters")
    public void typingIsMasked(String text, String label) {
        page().typeInto(field(label), text);
        assertEquals(text, page().value(field(label)), "Typed value");
        assertEquals("password", page().inputType(field(label)), label + " shows its text");
    }

    // ---------- Admin users list ----------

    @When("I search for the registered account on the Users page")
    public void iSearchForTheAccount() {
        users().open();
        users().searchWithButton(lastForm.get("username"));
    }

    @Then("the registered account should be listed with its details, a {string} {string} badge and today's date")
    public void accountIsListed(String colour, String status) {
        String username = lastForm.get("username");
        assertEquals(lastForm.get("fullName"), users().getCell(username, "user-fullname"));
        assertEquals(lastForm.get("email"), users().getCell(username, "user-email"));
        assertEquals(status, users().getStatus(username));
        assertEquals(colour, users().getBadgeColour(username), "Badge colour");
        assertEquals(registrationDate, users().getCell(username, "user-registered"), "Registered Date");
    }

    /** SRS 2.5: dates are shown in Sri Lanka time, for example "13 Dec 2026". */
    private static String todayInSriLanka() {
        return LocalDate.now(ZoneId.of("Asia/Colombo")).format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH));
    }
}
