package stepdefs.api;

import api.ApiClient;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import support.TestContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * API steps for M5 (Registration, Health and General Request Errors).
 * Status code, message, field error and login steps are shared from M2, registered Clients from M1.
 */
public class M5RegistrationApiSteps {

    public static final String PASSWORD = "Secret@123";

    private final TestContext context;
    private final M1DashboardApiSteps clients;
    private Map<String, String> lastForm;

    public M5RegistrationApiSteps(TestContext context, M1DashboardApiSteps clients) {
        this.context = context;
        this.clients = clients;
    }

    // ---------- Test data (also used by the UI steps) ----------

    /** Clients cannot be deleted in the app, so every run needs a new username and email. */
    public static String unique(int length) {
        return UUID.randomUUID().toString().replace("-", "").substring(0, length);
    }

    /** John Perera from the test case document, with a unique username and email. */
    public static Map<String, String> validForm() {
        String username = "john_" + unique(10);
        Map<String, String> form = new HashMap<>();
        form.put("fullName", "John Perera");
        form.put("email", username + "@example.com");
        form.put("username", username);
        form.put("password", PASSWORD);
        form.put("confirmPassword", PASSWORD);
        return form;
    }

    /** A new password is also confirmed, so only the password rule can fail. */
    public static Map<String, String> validFormWith(String field, String value) {
        Map<String, String> form = validForm();
        form.put(field, value);
        if (field.equals("password")) {
            form.put("confirmPassword", value);
        }
        return form;
    }

    /** A unique email with the given number of characters before the @ and in the domain name. */
    public static String email(int localLength, int domainLength) {
        String local = unique(12) + "a".repeat(localLength - 12);
        return local + "@" + "b".repeat(domainLength) + ".com";
    }

    /** A value of the exact length that breaks no other rule of the field. */
    public static String valueOfLength(String field, int length) {
        return switch (field) {
            case "fullName" -> "A".repeat(length);
            case "email" -> email(length - 50, 45); // 1 for "@" and 4 for ".com"
            case "username" -> length <= 32 ? unique(length) : unique(32) + "a".repeat(length - 32);
            case "password" -> "Aa1" + "x".repeat(length - 3);
            default -> throw new IllegalArgumentException("No length rule for " + field);
        };
    }

    /** True when the Admin users list holds an account with both the username and the email of the form. */
    public static boolean accountExists(Map<String, String> form) {
        return findAccount(form) != null;
    }

    public static Map<String, Object> findAccount(Map<String, String> form) {
        Response response = ApiClient.listUsers(ApiClient.loginAdmin(),
                Map.of("search", form.get("username"), "size", 100));
        assertEquals(200, response.statusCode(), response.asString());
        List<Map<String, Object>> users = response.jsonPath().getList("data.content");
        return users.stream()
                .filter(user -> form.get("username").equalsIgnoreCase(String.valueOf(user.get("username"))))
                .filter(user -> form.get("email").equalsIgnoreCase(String.valueOf(user.get("email"))))
                .findFirst().orElse(null);
    }

    private void register(Map<String, String> form) {
        lastForm = form;
        context.setLastResponse(ApiClient.register(form));
        // read by the shared Client login step
        context.setRegisteredUsername(form.get("username"));
        context.setRegisteredPassword(form.get("password"));
    }

    // ---------- Registration ----------

    @When("I register via API with valid details")
    public void registerWithValidDetails() {
        register(validForm());
    }

    @When("I register via API with the extra field {string} set to {string}")
    public void registerWithExtraField(String field, String value) {
        register(validFormWith(field, value));
    }

    @When("I register via API with {word} {string}")
    public void registerWith(String field, String value) {
        assertTrue(validForm().containsKey(field), "Unknown registration field: " + field);
        register(validFormWith(field, value));
    }

    @When("I register via API with a {int}-character {word}")
    public void registerWithLength(int length, String field) {
        String value = valueOfLength(field, length);
        assertEquals(length, value.length(), "Test data length");
        register(validFormWith(field, value));
    }

    /** kind is "normal" or "non-breaking" (U+00A0), which looks the same on the page. */
    @When("I register via API with a fullName of {int} {word} spaces")
    public void registerWithSpacesAsName(int count, String kind) {
        String space = switch (kind) {
            case "normal" -> " ";
            case "non-breaking" -> "\u00a0";
            default -> throw new IllegalArgumentException("Unknown kind of space: " + kind);
        };
        register(validFormWith("fullName", space.repeat(count)));
    }

    @When("I register via API with an email of {int} characters before the @ and a {int}-character domain name")
    public void registerWithEmailParts(int localLength, int domainLength) {
        String email = email(localLength, domainLength);
        assertEquals(100, email.length(), "The email must be exactly 100 characters");
        register(validFormWith("email", email));
    }

    @When("I register via API with the {word} of Client {string}")
    public void registerWithValueOfClient(String field, String key) {
        register(validFormWith(field, valueOfClient(field, key)));
    }

    @When("I register via API with the {word} of Client {string} in upper case")
    public void registerWithUpperCaseValueOfClient(String field, String key) {
        register(validFormWith(field, valueOfClient(field, key).toUpperCase()));
    }

    public String valueOfClient(String field, String key) {
        return switch (field) {
            case "username" -> clients.client(key).username();
            case "email" -> clients.client(key).email();
            default -> throw new IllegalArgumentException("Only username and email are unique, not " + field);
        };
    }

    @When("I register via API with an empty JSON object")
    public void registerWithEmptyObject() {
        context.setLastResponse(ApiClient.register(Map.of()));
    }

    @Then("the registered account should have role {string} and status {string}")
    public void registeredAccountHas(String role, String status) {
        JsonPath body = context.getLastResponse().jsonPath();
        assertEquals(role, body.getString("data.role"), "Role");
        assertEquals(status, body.getString("data.status"), "Status");
        assertEquals(lastForm.get("username"), body.getString("data.username"), "Username");
    }

    @Then("the response should not contain a token")
    public void responseHasNoToken() {
        Response response = context.getLastResponse();
        assertNull(response.jsonPath().get("data.token"), response.asString());
        assertNull(response.jsonPath().get("token"), response.asString());
        assertNull(response.header("Authorization"), "Authorization header in the response");
    }

    @Then("the Admin login should reject the registered account")
    public void adminLoginIsRejected() {
        Response response = ApiClient.adminLoginRaw(lastForm.get("username"), lastForm.get("password"));
        assertTrue(response.statusCode() >= 400 && response.statusCode() < 500,
                "Expected a 4xx status, got " + response.statusCode() + ": " + response.asString());
        assertNull(response.jsonPath().get("data.token"), response.asString());
    }

    @Then("the response should have exactly these field errors:")
    public void responseHasExactlyTheseErrors(DataTable table) {
        assertEquals(table.asMap(), context.getLastResponse().jsonPath().getMap("errors"));
    }

    @Then("no account should have been created")
    public void noAccountCreated() {
        assertFalse(accountExists(lastForm), "An account was created for " + lastForm.get("username"));
    }

    // ---------- Health and general request errors ----------

    @When("I send a {word} request to {string}")
    public void sendRequest(String method, String path) {
        context.setLastResponse(ApiClient.send(method, path, context.getActiveToken()));
    }

    @When("I send the registration body {string} as {string}")
    public void sendRawRegistration(String body, String contentType) {
        context.setLastResponse(ApiClient.registerRaw(contentType, body));
    }

    @Then("the health data should show database {string} and status {string}")
    public void healthDataShows(String database, String status) {
        JsonPath body = context.getLastResponse().jsonPath();
        assertEquals(database, body.getString("data.database"), "Database");
        assertEquals(status, body.getString("data.status"), "Application");
    }

    @Then("the response should use the common error format")
    public void responseUsesCommonErrorFormat() {
        Response response = context.getLastResponse();
        assertEquals(Boolean.FALSE, response.jsonPath().get("success"), response.asString());
        String message = response.jsonPath().getString("message");
        assertNotNull(message, "No message: " + response.asString());
        assertFalse(message.isBlank(), "Blank message: " + response.asString());
    }
}
