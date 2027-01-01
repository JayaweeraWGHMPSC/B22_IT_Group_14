package stepdefs.api;

import api.ApiClient;
import config.ConfigReader;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.response.Response;
import support.TestContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** API steps for M1 (Dashboard and User Management). Login, status code and message steps are shared from M2. */
public class M1DashboardApiSteps {

    /** A Client account registered by a test. */
    public record TestClient(int id, String username, String fullName, String email, String registeredAt) {
    }

    private final TestContext context;
    private final M2CategoryApiSteps categorySteps;
    private final Map<String, TestClient> clientsByKey = new HashMap<>();
    private final Map<String, String> plantNamesByKey = new HashMap<>();
    private final List<List<Response>> parallelRounds = new ArrayList<>();
    private JsonPath summaryBefore;
    private String savedClientToken;
    private boolean defaultClientChanged;

    public M1DashboardApiSteps(TestContext context, M2CategoryApiSteps categorySteps) {
        this.context = context;
        this.categorySteps = categorySteps;
    }

    // ---------- Helpers (also used by the UI steps) ----------

    public TestClient client(String key) {
        TestClient client = clientsByKey.get(key);
        assertNotNull(client, "Unknown Client key: " + key);
        return client;
    }

    public String plantName(String key) {
        return plantNamesByKey.get(key);
    }

    public JsonPath summaryBefore() {
        return summaryBefore;
    }

    /** Reads decimals as BigDecimal so money values are exact. */
    public static JsonPath json(Response response) {
        return response.jsonPath(JsonPathConfig.jsonPathConfig()
                .numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
    }

    public static int totalOf(String path, Map<String, ?> params) {
        Response response = ApiClient.getAdminList(ApiClient.loginAdmin(), path, params);
        assertEquals(200, response.statusCode(), response.asString());
        return response.jsonPath().getInt("data.totalElements");
    }

    public String statusOf(TestClient client) {
        Response response = ApiClient.listUsers(ApiClient.loginAdmin(), Map.of("search", client.username()));
        return response.jsonPath().getString("data.content.find { it.id == " + client.id() + " }.status");
    }

    private int defaultClientId() {
        String username = ConfigReader.clientUsername();
        Response response = ApiClient.listUsers(ApiClient.loginAdmin(), Map.of("search", username, "size", 100));
        return response.jsonPath().getInt("data.content.find { it.username == '" + username + "' }.id");
    }

    private List<Map<String, Object>> listedUsers() {
        return context.getLastResponse().jsonPath().getList("data.content");
    }

    private List<Object> listedUsernames() {
        return listedUsers().stream().map(user -> user.get("username")).toList();
    }

    /** Other tests log in with the default Client, so it must always be left active. */
    @After
    public void reactivateDefaultClient() {
        if (defaultClientChanged) {
            ApiClient.activateUser(ApiClient.loginAdmin(), defaultClientId());
        }
    }

    public void markDefaultClientChanged() {
        defaultClientChanged = true;
    }

    // ---------- Test data ----------

    @Given("a plant {string} with price {double} and quantity {int} exists under {string}")
    public void aPlantExists(String key, double price, int quantity, String subKey) {
        String name = "M1" + UUID.randomUUID().toString().substring(0, 6) + key;
        Response response = ApiClient.createPlant(ApiClient.loginAdmin(), name,
                categorySteps.getCategoryIdForKey(subKey), price, quantity);
        assertEquals(201, response.statusCode(), "Setup failed creating plant: " + response.asString());
        plantNamesByKey.put(key, name);
        context.rememberPlant(name, response.jsonPath().getInt("data.id"));
    }

    @Given("the Admin sells {int} of plant {string}")
    public void theAdminSells(int quantity, String key) {
        rememberSale(ApiClient.createSale(ApiClient.loginAdmin(), context.getPlantId(plantName(key)), quantity));
    }

    @Given("the default Client buys {int} of plant {string}")
    public void theDefaultClientBuys(int quantity, String key) {
        rememberSale(ApiClient.purchasePlant(ApiClient.loginClient(), context.getPlantId(plantName(key)), quantity));
    }

    private void rememberSale(Response response) {
        assertEquals(201, response.statusCode(), "Setup failed creating sale: " + response.asString());
        context.rememberSale(response.jsonPath().getInt("data.id"));
    }

    @Given("a Client {string} is registered")
    public void aClientIsRegistered(String key) {
        String username = "m1_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String fullName = "M1 Test Client";
        String email = username + "@example.com";
        Response response = ApiClient.registerClient(fullName, email, username, "Password1");
        assertEquals(201, response.statusCode(), "Setup failed registering Client: " + response.asString());
        JsonPath data = response.jsonPath();
        clientsByKey.put(key, new TestClient(data.getInt("data.id"), username, fullName, email,
                data.getString("data.registeredAt")));
    }

    @Given("at least {int} Clients exist")
    public void atLeastClientsExist(int minimum) {
        for (int i = totalOf("users", Map.of()); i < minimum; i++) {
            aClientIsRegistered("extra" + i);
        }
    }

    @Given("Client {string} has been deactivated")
    public void clientHasBeenDeactivated(String key) {
        Response response = ApiClient.deactivateUser(ApiClient.loginAdmin(), client(key).id());
        assertEquals(200, response.statusCode(), "Setup failed deactivating Client: " + response.asString());
    }

    @Given("I note the current dashboard summary")
    public void iNoteTheCurrentDashboardSummary() {
        summaryBefore = json(ApiClient.getDashboardSummary(ApiClient.loginAdmin()));
    }

    // ---------- Dashboard ----------

    @When("I request the dashboard summary")
    public void iRequestTheDashboardSummary() {
        context.setLastResponse(ApiClient.getDashboardSummary(context.getActiveToken()));
    }

    @Then("every dashboard count should match its Admin list endpoint")
    public void everyCountMatchesItsList() {
        JsonPath summary = json(context.getLastResponse());
        String token = ApiClient.loginAdmin();
        int mains = ApiClient.getAdminList(token, "categories/main", Map.of()).jsonPath().getList("data").size();
        int subs = ApiClient.getAdminList(token, "categories/sub", Map.of()).jsonPath().getList("data").size();

        assertEquals(mains, summary.getInt("data.categories.mainCategories"), "Main categories");
        assertEquals(subs, summary.getInt("data.categories.subCategories"), "Sub-categories");
        assertEquals(totalOf("plants", Map.of()), summary.getInt("data.plants.total"), "Total plants");
        assertEquals(sumOfLists(token, "plants", "quantity", true), BigDecimal.valueOf(summary.getInt("data.plants.lowStock")), "Low stock");
        assertEquals(totalOf("sales", Map.of()), summary.getInt("data.sales.total"), "Total sales");
        assertEquals(0, sumOfLists(token, "sales", "totalPrice", false)
                .compareTo(new BigDecimal(summary.getString("data.sales.revenue"))), "Revenue");
        assertEquals(totalOf("users", Map.of()), summary.getInt("data.users.total"), "Total users");
        assertEquals(totalOf("users", Map.of("status", "ACTIVE")), summary.getInt("data.users.active"), "Active users");
        assertEquals(totalOf("users", Map.of("status", "INACTIVE")), summary.getInt("data.users.inactive"), "Inactive users");
    }

    /** Reads every page of a list. Adds up the field, or counts the values below 5 (low stock). */
    private BigDecimal sumOfLists(String token, String path, String field, boolean countLowStock) {
        BigDecimal result = BigDecimal.ZERO;
        int pages = 1;
        for (int page = 1; page <= pages; page++) {
            JsonPath body = json(ApiClient.getAdminList(token, path, Map.of("page", page, "size", 100)));
            pages = body.getInt("data.totalPages");
            List<Object> values = body.getList("data.content." + field);
            for (Object value : values) {
                BigDecimal number = new BigDecimal(value.toString());
                if (!countLowStock) {
                    result = result.add(number);
                } else if (number.compareTo(BigDecimal.valueOf(5)) < 0) {
                    result = result.add(BigDecimal.ONE);
                }
            }
        }
        return result;
    }

    @Then("total plants should increase by {int} and low stock should increase by {int}")
    public void plantCountsIncrease(int plants, int lowStock) {
        JsonPath after = json(context.getLastResponse());
        assertEquals(summaryBefore.getInt("data.plants.total") + plants, after.getInt("data.plants.total"), "Total plants");
        assertEquals(summaryBefore.getInt("data.plants.lowStock") + lowStock, after.getInt("data.plants.lowStock"), "Low stock");
    }

    @Then("total sales should increase by {int} and revenue should increase by {string}")
    public void salesIncrease(int sales, String revenue) {
        JsonPath after = json(context.getLastResponse());
        assertEquals(summaryBefore.getInt("data.sales.total") + sales, after.getInt("data.sales.total"), "Total sales");
        BigDecimal increase = new BigDecimal(after.getString("data.sales.revenue"))
                .subtract(new BigDecimal(summaryBefore.getString("data.sales.revenue")));
        assertEquals(0, new BigDecimal(revenue).compareTo(increase), "Revenue increased by " + increase);
    }

    // ---------- User list ----------

    @When("I request the user list")
    public void iRequestTheUserList() {
        context.setLastResponse(ApiClient.listUsers(context.getActiveToken(), Map.of()));
    }

    @When("I request the user list with search {string}")
    public void iRequestTheUserListWithSearch(String search) {
        context.setLastResponse(ApiClient.listUsers(context.getActiveToken(), Map.of("search", search)));
    }

    @When("I request the user list with status {string}")
    public void iRequestTheUserListWithStatus(String status) {
        context.setLastResponse(ApiClient.listUsers(context.getActiveToken(), Map.of("status", status)));
    }

    @Then("the user list should have {int} Clients sorted by newest registration")
    public void userListIsSorted(int expectedSize) {
        List<Instant> dates = listedUsers().stream()
                .map(user -> Instant.parse(user.get("registeredAt").toString())).toList();
        assertEquals(expectedSize, dates.size(), "Records on page 1");
        for (int i = 1; i < dates.size(); i++) {
            assertFalse(dates.get(i).isAfter(dates.get(i - 1)), "Not sorted by newest first: " + dates);
        }
    }

    @Then("every listed user should have complete details with a UTC registration time")
    public void usersHaveCompleteDetails() {
        for (Map<String, Object> user : listedUsers()) {
            for (String field : List.of("username", "fullName", "email", "registeredAt", "status")) {
                assertNotNull(user.get(field), field + " is missing: " + user);
            }
            assertTrue(user.get("registeredAt").toString().endsWith("Z"), "Not UTC: " + user);
        }
    }

    @Then("the user list should not contain an Admin account")
    public void noAdminInList() {
        assertTrue(listedUsers().stream().allMatch(user -> "CLIENT".equals(user.get("role"))), "Found a non-Client");
        Response search = ApiClient.listUsers(context.getActiveToken(), Map.of("search", ConfigReader.adminUsername()));
        assertFalse(search.jsonPath().getList("data.content.username").contains(ConfigReader.adminUsername()),
                "Admin account is in the user list");
    }

    @Then("the user list should contain the default Client")
    public void listContainsDefaultClient() {
        assertTrue(listedUsernames().contains(ConfigReader.clientUsername()), "Listed: " + listedUsernames());
    }

    @Then("the user list should contain Client {string}")
    public void listContainsClient(String key) {
        assertTrue(listedUsernames().contains(client(key).username()), "Listed: " + listedUsernames());
    }

    @Then("every listed user should contain {string} in the username or email")
    public void everyUserMatchesSearch(String search) {
        String expected = search.toLowerCase();
        assertTrue(listedUsers().stream().allMatch(user ->
                (user.get("username") + " " + user.get("email")).toLowerCase().contains(expected)), "Listed: " + listedUsers());
    }

    @Then("the user list should be empty")
    public void userListIsEmpty() {
        assertTrue(listedUsers().isEmpty(), "Listed: " + listedUsernames());
    }

    @Then("every listed user should have status {string}")
    public void everyUserHasStatus(String status) {
        assertFalse(listedUsers().isEmpty(), "No users listed");
        assertTrue(listedUsers().stream().allMatch(user -> status.equals(user.get("status"))), "Listed: " + listedUsers());
    }

    // ---------- Activate and deactivate ----------

    @When("I deactivate Client {string} via API")
    public void iDeactivateClient(String key) {
        context.setLastResponse(ApiClient.deactivateUser(context.getActiveToken(), client(key).id()));
    }

    @Then("Client {string} should have status {string} in the user list")
    public void clientHasStatus(String key, String status) {
        assertEquals(status, statusOf(client(key)));
    }

    @Given("the default Client is logged in with a saved token")
    public void defaultClientIsLoggedIn() {
        savedClientToken = ApiClient.loginClient();
        assertEquals(200, ApiClient.getMyPurchases(savedClientToken).statusCode(), "Token should work at first");
    }

    @When("I deactivate the default Client via API")
    public void iDeactivateTheDefaultClient() {
        markDefaultClientChanged();
        context.setLastResponse(ApiClient.deactivateUser(context.getActiveToken(), defaultClientId()));
    }

    @When("I activate the default Client via API")
    public void iActivateTheDefaultClient() {
        context.setLastResponse(ApiClient.activateUser(context.getActiveToken(), defaultClientId()));
    }

    @When("I request My Purchases with the saved token")
    public void iRequestPurchasesWithSavedToken() {
        context.setLastResponse(ApiClient.getMyPurchases(savedClientToken));
    }

    @When("the default Client logs in again and requests My Purchases")
    public void defaultClientLogsInAgain() {
        context.setLastResponse(ApiClient.getMyPurchases(ApiClient.loginClient()));
    }

    @When("I try to deactivate the Admin account via API")
    public void iTryToDeactivateTheAdmin() {
        int adminId = ApiClient.adminLoginRaw(ConfigReader.adminUsername(), ConfigReader.adminPassword())
                .jsonPath().getInt("data.user.id");
        context.setLastResponse(ApiClient.deactivateUser(context.getActiveToken(), adminId));
    }

    @When("I try to activate user ID {int} via API")
    public void iTryToActivateUserId(int id) {
        context.setLastResponse(ApiClient.activateUser(context.getActiveToken(), id));
    }

    @Then("the Admin account can still log in")
    public void adminCanStillLogIn() {
        assertEquals(200, ApiClient.adminLoginRaw(ConfigReader.adminUsername(), ConfigReader.adminPassword()).statusCode());
    }

    // ---------- Requests at the same time ----------

    @When("I send {int} deactivate requests at the same time for Client {string} in {int} rounds")
    public void iSendParallelRequests(int requests, String key, int rounds) throws Exception {
        int id = client(key).id();
        String token = context.getActiveToken();
        ExecutorService threads = Executors.newFixedThreadPool(requests);
        try {
            for (int round = 0; round < rounds; round++) {
                if (round > 0) {
                    ApiClient.activateUser(token, id);
                }
                CyclicBarrier start = new CyclicBarrier(requests); // releases all threads together
                List<Future<Response>> futures = new ArrayList<>();
                for (int i = 0; i < requests; i++) {
                    futures.add(threads.submit(() -> {
                        start.await();
                        return ApiClient.deactivateUser(token, id);
                    }));
                }
                List<Response> responses = new ArrayList<>();
                for (Future<Response> future : futures) {
                    responses.add(future.get());
                }
                parallelRounds.add(responses);
            }
        } finally {
            threads.shutdownNow();
        }
    }

    @Then("each round should have exactly {int} success and the rest {string}")
    public void eachRoundHasOneSuccess(int expectedSuccesses, String rejection) {
        List<Long> successes = new ArrayList<>();
        for (List<Response> round : parallelRounds) {
            successes.add(round.stream().filter(response -> response.statusCode() == 200).count());
            for (Response response : round) {
                if (response.statusCode() != 200) {
                    assertEquals(409, response.statusCode(), response.asString());
                    assertEquals(rejection, response.jsonPath().getString("message"));
                }
            }
        }
        assertTrue(successes.stream().allMatch(count -> count == expectedSuccesses),
                "Successful requests in each round (expected " + expectedSuccesses + "): " + successes);
    }
}
