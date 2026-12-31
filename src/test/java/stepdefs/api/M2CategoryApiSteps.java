package stepdefs.api;

import api.ApiClient;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.TestContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class M2CategoryApiSteps {

    private final TestContext context;
    private final Map<String, String> categoryNamesByKey = new HashMap<>();
    private final Map<String, String> plantNamesByKey = new HashMap<>();
    private String lastRequestedCategoryName;

    public M2CategoryApiSteps(TestContext context) {
        this.context = context;
    }

    public static String uniqueCategoryName(String prefix) {
        String raw = UUID.randomUUID().toString().replace("-", "");
        String candidate = prefix + raw;
        return candidate.length() > 8 ? candidate.substring(0, 8) : candidate;
    }

    private String resolveCategoryName(String key) {
        String name = categoryNamesByKey.get(key);
        if (name == null) {
            throw new IllegalStateException("Unknown category key: " + key);
        }
        return name;
    }

    private int resolveCategoryId(String key) {
        Integer id = context.getCategoryId(resolveCategoryName(key));
        if (id == null) {
            throw new IllegalStateException("Unknown category ID for key: " + key);
        }
        return id;
    }

    private int resolvePlantId(String key) {
        String name = plantNamesByKey.get(key);
        if (name == null) {
            throw new IllegalStateException("Unknown plant key: " + key);
        }
        Integer id = context.getPlantId(name);
        if (id == null) {
            throw new IllegalStateException("Unknown plant ID for key: " + key);
        }
        return id;
    }

    @Given("I am authenticated as an Admin via API")
    public void iAmAuthenticatedAsAdmin() {
        context.setActiveToken(ApiClient.loginAdmin());
    }

    @Given("I am authenticated as a Client via API")
    public void iAmAuthenticatedAsClient() {
        context.setActiveToken(ApiClient.loginClient());
    }

    @Given("I have no authentication token")
    public void iHaveNoAuthenticationToken() {
        context.setActiveToken(null);
    }

    @Given("a main category exists via API with key {string}")
    @Given("an Admin creates a main category with key {string} via API")
    public void aMainCategoryExistsWithKey(String key) {
        String adminToken = ApiClient.loginAdmin();
        String prefix = key.equals("sortMainA") ? "A" : (key.equals("sortMainB") ? "Z" : "M");
        String name = uniqueCategoryName(prefix);
        Response response = ApiClient.createCategory(adminToken, name, null);
        assertEquals(201, response.statusCode(), "Setup failed creating main category: " + response.asString());
        int id = response.jsonPath().getInt("data.id");
        categoryNamesByKey.put(key, name);
        context.rememberCategory(name, id, false);
    }

    @Given("a sub-category exists via API with key {string} under {string}")
    public void aSubCategoryExistsWithKeyUnder(String key, String parentKey) {
        String adminToken = ApiClient.loginAdmin();
        int parentId = resolveCategoryId(parentKey);
        String name = uniqueCategoryName("S");
        Response response = ApiClient.createCategory(adminToken, name, parentId);
        assertEquals(201, response.statusCode(), "Setup failed creating sub-category: " + response.asString());
        int id = response.jsonPath().getInt("data.id");
        categoryNamesByKey.put(key, name);
        context.rememberCategory(name, id, true);
    }

    @Given("{int} plants exist via API under sub-category {string}")
    public void plantsExistViaApiUnderSubCategory(int count, String subKey) {
        String adminToken = ApiClient.loginAdmin();
        int subId = resolveCategoryId(subKey);
        for (int i = 0; i < count; i++) {
            String plantName = "Plant" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
            Response response = ApiClient.createPlant(adminToken, plantName, subId, 15.00, 4);
            assertEquals(201, response.statusCode(), "Setup failed creating plant: " + response.asString());
            context.rememberPlant(plantName, response.jsonPath().getInt("data.id"));
        }
    }

    @Given("a new Client account is registered via API with valid unique details")
    public void aNewClientAccountIsRegistered() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        String username = "client_" + suffix;
        String email = username + "@test.com";
        String password = "Password1";

        Response response = ApiClient.registerClient("Test Client " + suffix, email, username, password);
        assertEquals(201, response.statusCode(), "Registration setup failed: " + response.asString());
        context.setRegisteredUsername(username);
        context.setRegisteredPassword(password);
    }

    @Given("an Admin creates a main category {string}, sub-category {string}, and plant {string} with price {double} and quantity {int}")
    public void adminCreatesCategorySubAndPlant(String mainKey, String subKey, String plantKey, double price, int qty) {
        aMainCategoryExistsWithKey(mainKey);
        aSubCategoryExistsWithKeyUnder(subKey, mainKey);

        String adminToken = ApiClient.loginAdmin();
        int subId = resolveCategoryId(subKey);
        String plantName = "Rose" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        Response response = ApiClient.createPlant(adminToken, plantName, subId, price, qty);
        assertEquals(201, response.statusCode(), "Setup failed creating plant: " + response.asString());
        int plantId = response.jsonPath().getInt("data.id");
        plantNamesByKey.put(plantKey, plantName);
        context.rememberPlant(plantName, plantId);
        context.setLastInitialStock(qty);
    }

    @When("I send a POST request to create a main category named with a unique 6-character name")
    @When("I send a POST request to create a main category with a unique 6-character name")
    public void iCreateMainCategoryWithUniqueName() {
        lastRequestedCategoryName = uniqueCategoryName("C").substring(0, 6);
        Response response = ApiClient.createCategory(context.getActiveToken(), lastRequestedCategoryName, null);
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            Integer id = response.jsonPath().get("data.id");
            if (id != null) {
                context.rememberCategory(lastRequestedCategoryName, id, false);
            }
        }
    }

    @When("I send a POST request to create a sub-category under {string} with a unique 6-character name")
    public void iCreateSubCategoryWithUniqueName(String parentKey) {
        int parentId = resolveCategoryId(parentKey);
        lastRequestedCategoryName = uniqueCategoryName("S").substring(0, 6);
        Response response = ApiClient.createCategory(context.getActiveToken(), lastRequestedCategoryName, parentId);
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            Integer id = response.jsonPath().get("data.id");
            if (id != null) {
                context.rememberCategory(lastRequestedCategoryName, id, true);
            }
        }
    }

    @When("I send a POST request to create a main category named {string}")
    public void iCreateMainCategoryNamed(String name) {
        lastRequestedCategoryName = name;
        Response response = ApiClient.createCategory(context.getActiveToken(), name, null);
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            Integer id = response.jsonPath().get("data.id");
            if (id != null) {
                context.rememberCategory(name, id, false);
            }
        }
    }

    @When("I send a POST request to create a main category with the uppercase name of {string}")
    public void iCreateMainCategoryWithUppercaseName(String key) {
        String uppercaseName = resolveCategoryName(key).toUpperCase();
        Response response = ApiClient.createCategory(context.getActiveToken(), uppercaseName, null);
        context.setLastResponse(response);
    }

    @When("I send a POST request to create a sub-category under {string} named {string}")
    public void iCreateSubCategoryUnderNamed(String parentKey, String name) {
        int parentId = resolveCategoryId(parentKey);
        Response response = ApiClient.createCategory(context.getActiveToken(), name, parentId);
        context.setLastResponse(response);
    }

    @When("I send a PUT request to update category {string} with itself as parentId")
    public void iUpdateCategoryWithSelfAsParent(String key) {
        int id = resolveCategoryId(key);
        String name = resolveCategoryName(key);
        Response response = ApiClient.updateCategory(context.getActiveToken(), id, name, id);
        context.setLastResponse(response);
    }

    @When("I send a DELETE request for category {string}")
    public void iDeleteCategory(String key) {
        int id = resolveCategoryId(key);
        Response response = ApiClient.deleteCategory(context.getActiveToken(), id);
        context.setLastResponse(response);
        if (response.statusCode() == 200) {
            context.forgetCategoryIdForCleanup(id);
        }
    }

    @When("I send a POST request to create a plant under {string} with price {double} and quantity {int}")
    public void iCreatePlantUnderSub(String subKey, double price, int qty) {
        int subId = resolveCategoryId(subKey);
        String plantName = "ZeroP" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        Response response = ApiClient.createPlant(context.getActiveToken(), plantName, subId, price, qty);
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            Integer id = response.jsonPath().get("data.id");
            if (id != null) {
                context.rememberPlant(plantName, id);
            }
        }
    }

    @When("I send a GET request to list categories with page {int} and size {int}")
    public void iListCategoriesWithPageAndSize(int page, int size) {
        Response response = ApiClient.listCategories(context.getActiveToken(), Map.of("page", page, "size", size));
        context.setLastResponse(response);
    }

    @When("I send a GET request to list categories without query parameters")
    public void iListCategoriesWithoutParams() {
        Response response = ApiClient.listCategories(context.getActiveToken(), Map.of());
        context.setLastResponse(response);
    }

    @When("I send a POST request to Client login with the newly registered credentials")
    public void iLoginWithNewlyRegisteredClient() {
        Response response = ApiClient.clientLoginRaw(context.getRegisteredUsername(), context.getRegisteredPassword());
        context.setLastResponse(response);
    }

    @When("I send a POST request to purchase quantity {int} of plant {string}")
    public void iPurchasePlant(int quantity, String plantKey) {
        int plantId = resolvePlantId(plantKey);
        Response response = ApiClient.purchasePlant(context.getActiveToken(), plantId, quantity);
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            Integer saleId = response.jsonPath().get("data.id");
            if (saleId != null) {
                context.rememberSale(saleId);
            }
        }
    }

    @Then("the response status code should be {int}")
    public void theResponseStatusCodeShouldBe(int expectedStatus) {
        Response response = context.getLastResponse();
        assertEquals(expectedStatus, response.statusCode(),
                "Unexpected status code. Body: " + response.asString());
    }

    @Then("the response should have success {word} and message {string}")
    public void theResponseShouldHaveSuccessAndMessage(String expectedSuccess, String expectedMessage) {
        Response response = context.getLastResponse();
        assertEquals(Boolean.parseBoolean(expectedSuccess), response.jsonPath().getBoolean("success"),
                "Unexpected success flag. Body: " + response.asString());
        assertEquals(expectedMessage, response.jsonPath().getString("message"),
                "Unexpected message. Body: " + response.asString());
    }

    @Then("the created category response should contain an id and the requested name with no parent")
    public void theCreatedCategoryHasNoParent() {
        Response response = context.getLastResponse();
        assertNotNull(response.jsonPath().get("data.id"), "data.id should not be null");
        assertEquals(lastRequestedCategoryName, response.jsonPath().getString("data.name"));
        assertTrue(response.jsonPath().get("data.parentId") == null,
                "Expected no parentId for main category, got: " + response.jsonPath().get("data.parentId"));
    }

    @Then("the created category response should contain the requested name under parent {string}")
    public void theCreatedCategoryHasParent(String parentKey) {
        Response response = context.getLastResponse();
        int expectedParentId = resolveCategoryId(parentKey);
        String expectedParentName = resolveCategoryName(parentKey);
        assertEquals(lastRequestedCategoryName, response.jsonPath().getString("data.name"));

        Integer actualParentId = response.jsonPath().get("data.parentId");
        String actualParentName = response.jsonPath().getString("data.parentName");
        assertTrue(Integer.valueOf(expectedParentId).equals(actualParentId)
                        || expectedParentName.equals(actualParentName),
                "Expected parent " + expectedParentName + " (" + expectedParentId + "), body: " + response.asString());
    }

    @Then("the response field error for {string} should be {string}")
    public void theResponseFieldErrorShouldBe(String field, String expectedError) {
        Response response = context.getLastResponse();
        assertEquals(expectedError, response.jsonPath().getString("errors." + field),
                "Unexpected error for field '" + field + "'. Body: " + response.asString());
    }

    @Then("category {string} should still exist via Admin GET")
    public void categoryShouldStillExist(String key) {
        int id = resolveCategoryId(key);
        String adminToken = ApiClient.loginAdmin();
        Response response = ApiClient.getCategory(adminToken, id);
        assertEquals(200, response.statusCode(), "Expected category to still exist, got: " + response.asString());
    }

    @Then("a follow-up GET for category {string} should return {int} with message {string}")
    public void followUpGetCategory(String key, int expectedStatus, String expectedMessage) {
        int id = resolveCategoryId(key);
        Response response = ApiClient.getCategory(context.getActiveToken(), id);
        assertEquals(expectedStatus, response.statusCode(), "Unexpected GET status: " + response.asString());
        assertEquals(expectedMessage, response.jsonPath().getString("message"));
    }

    @Then("the response should contain a non-empty bearer token")
    public void responseContainsBearerToken() {
        String token = context.getLastResponse().jsonPath().getString("data.token");
        assertNotNull(token, "data.token should not be null");
        assertFalse(token.isBlank(), "data.token should not be blank");
    }

    @Then("GET public plant details for {string} should show availableQuantity {int} and stockLabel {string}")
    public void getPublicPlantShowsUpdatedStock(String plantKey, int expectedQty, String expectedLabel) {
        int plantId = resolvePlantId(plantKey);
        Response response = ApiClient.getPublicPlant(plantId);
        assertEquals(200, response.statusCode(), "Public plant GET failed: " + response.asString());
        assertEquals(expectedQty, response.jsonPath().getInt("data.availableQuantity"),
                "Stock quantity mismatch. Body: " + response.asString());
        assertEquals(expectedLabel, response.jsonPath().getString("data.stockLabel"),
                "Stock label mismatch. Body: " + response.asString());
    }

    /** Helper exposed for UI steps that reference categories created via API steps. */
    public String getCategoryNameForKey(String key) {
        return resolveCategoryName(key);
    }

    public int getCategoryIdForKey(String key) {
        return resolveCategoryId(key);
    }
}
