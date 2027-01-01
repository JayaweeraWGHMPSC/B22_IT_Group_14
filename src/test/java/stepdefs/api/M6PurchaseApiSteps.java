package stepdefs.api;

import api.ApiClient;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.TestContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** API steps for M6 Buy Plant and My Purchases. Plants are created by the M4 steps. */
public class M6PurchaseApiSteps {

    public static final String REGISTERED_PASSWORD = "Password1";

    private final TestContext context;
    private final M4SalesApiSteps plants;
    private final Map<String, String> usernames = new HashMap<>();
    private final List<Response> parallelResponses = new ArrayList<>();

    public M6PurchaseApiSteps(TestContext context, M4SalesApiSteps plants) {
        this.context = context;
        this.plants = plants;
    }

    // ---------- helpers ----------

    private void rememberForCleanup(Response response) {
        if (response.statusCode() == 201) {
            context.rememberSale(response.jsonPath().getInt("data.id"));
        }
    }

    private void buy(Map<String, ?> body) {
        Response response = ApiClient.purchase(context.getActiveToken(), body);
        context.setLastResponse(response);
        rememberForCleanup(response);
    }

    private List<Map<String, Object>> salesOf(String key) {
        Response response = ApiClient.listSales(ApiClient.loginAdmin(), Map.of("search", plants.plantName(key)));
        assertEquals(200, response.statusCode(), response.asString());
        return response.jsonPath().getList("data.content");
    }

    /** For purchases made on the page, where the test does not see the sale ID. */
    public void rememberSalesForCleanup(String key) {
        salesOf(key).forEach(sale -> context.rememberSale((Integer) sale.get("id")));
    }

    public String username(String clientKey) {
        return usernames.get(clientKey);
    }

    private String login(String clientKey) {
        return ApiClient.login("/api/client/public/auth/login", username(clientKey), REGISTERED_PASSWORD);
    }

    private static void assertMoney(String expected, Object actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(actual.toString())),
                "Expected " + expected + " but got " + actual);
    }

    // ---------- setup ----------

    @Given("a Client {string} is registered like on the web page")
    public void clientIsRegistered(String clientKey) {
        String username = "m6_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        Response response = ApiClient.registerClientLikeWebPage("M6 Test Client", username + "@example.com",
                username, REGISTERED_PASSWORD);
        assertEquals(201, response.statusCode(), response.asString());
        usernames.put(clientKey, username);
    }

    @Given("I am authenticated as Client {string} via API")
    public void authenticatedAsClient(String clientKey) {
        context.setActiveToken(login(clientKey));
    }

    @Given("Client {string} has bought {int} of {string}")
    public void clientHasBought(String clientKey, int quantity, String key) {
        Response response = ApiClient.purchasePlant(login(clientKey), plants.plantId(key), quantity);
        assertEquals(201, response.statusCode(), response.asString());
        rememberForCleanup(response);
    }

    @When("the Admin changes the price of {string} to {double}")
    public void adminChangesPrice(String key, double price) {
        String token = ApiClient.loginAdmin();
        Response plant = ApiClient.getPlant(token, plants.plantId(key));
        Response response = ApiClient.updatePlant(token, plants.plantId(key), plants.plantName(key),
                plant.jsonPath().getInt("data.categoryId"), price, plant.jsonPath().getInt("data.quantity"));
        assertEquals(200, response.statusCode(), response.asString());
    }

    // ---------- requests ----------

    @When("I request the Buy Plant data of {string}")
    public void requestBuyInfo(String key) {
        context.setLastResponse(ApiClient.getBuyInfo(context.getActiveToken(), plants.plantId(key)));
    }

    @When("I buy {int} of {string} via API")
    public void buyViaApi(int quantity, String key) {
        buy(Map.of("plantId", plants.plantId(key), "quantity", quantity));
    }

    @When("I buy {string} via API with the quantity {word}")
    public void buyWithQuantity(String key, String quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("plantId", plants.plantId(key));
        if (!quantity.equals("missing")) {
            body.put("quantity", new BigDecimal(quantity));
        }
        buy(body);
    }

    @When("I request My Purchases with the current token")
    public void requestMyPurchases() {
        context.setLastResponse(ApiClient.getMyPurchases(context.getActiveToken()));
    }

    @When("I send {int} purchases of {int} {string} at the same time")
    public void buyAtTheSameTime(int requests, int quantity, String key) throws Exception {
        String token = context.getActiveToken();
        int plantId = plants.plantId(key);
        CyclicBarrier start = new CyclicBarrier(requests);
        Callable<Response> purchase = () -> {
            start.await();
            return ApiClient.purchasePlant(token, plantId, quantity);
        };
        try (ExecutorService pool = Executors.newFixedThreadPool(requests)) {
            for (Future<Response> result : pool.invokeAll(Collections.nCopies(requests, purchase))) {
                parallelResponses.add(result.get());
            }
        }
        parallelResponses.forEach(this::rememberForCleanup);
    }

    // ---------- checks ----------

    @Then("the Buy Plant data should show {string} with unit price {string} and {int} available")
    public void buyInfoShows(String key, String unitPrice, int stock) {
        Response response = context.getLastResponse();
        assertEquals(plants.plantName(key), response.jsonPath().getString("data.plantName"));
        // the raw text is checked because a parsed number would lose the trailing zero
        assertTrue(response.asString().contains("\"unitPrice\":" + unitPrice + ","), response.asString());
        assertEquals(stock, response.jsonPath().getInt("data.availableStock"));
        assertFalse(response.jsonPath().getBoolean("data.outOfStock"));
    }

    @Then("the purchase should show {string}, quantity {int}, unit price {string}, total {string} and a UTC date")
    public void purchaseShows(String key, int quantity, String unitPrice, String total) {
        Map<String, Object> purchase = context.getLastResponse().jsonPath().getMap("data");
        assertEquals(plants.plantName(key), purchase.get("plantName"));
        assertEquals(quantity, purchase.get("quantity"));
        assertMoney(unitPrice, purchase.get("unitPrice"));
        assertMoney(total, purchase.get("totalPrice"));
        assertTrue(purchase.get("purchaseDate").toString().endsWith("Z"), "Not UTC: " + purchase.get("purchaseDate"));
    }

    @Then("the Admin sales list should show {int} sale(s) of {string} to {string}")
    public void adminSalesShow(int count, String key, String customer) {
        List<Map<String, Object>> sales = salesOf(key);
        assertEquals(count, sales.size(), sales.toString());
        sales.forEach(sale -> assertEquals(customer, sale.get("customer")));
    }

    @Then("no sale should exist for {string}")
    public void noSaleExists(String key) {
        assertEquals(List.of(), salesOf(key));
    }

    @Then("the returned purchases should include {string} but not {string}")
    public void purchasesInclude(String included, String excluded) {
        List<String> names = context.getLastResponse().jsonPath().getList("data.content.plantName");
        assertTrue(names.contains(plants.plantName(included)), names.toString());
        assertFalse(names.contains(plants.plantName(excluded)), names.toString());
    }

    @Then("the returned purchases should be only {string}")
    public void purchasesAreOnly(String key) {
        assertEquals(List.of(plants.plantName(key)),
                context.getLastResponse().jsonPath().getList("data.content.plantName"));
    }

    @Then("the returned purchase of {string} should show unit price {string} and total {string}")
    public void returnedPurchaseShows(String key, String unitPrice, String total) {
        List<Map<String, Object>> purchases = context.getLastResponse().jsonPath().getList("data.content");
        Map<String, Object> purchase = purchases.stream()
                .filter(p -> p.get("plantName").equals(plants.plantName(key))).findFirst()
                .orElseThrow(() -> new AssertionError("No purchase of " + plants.plantName(key)));
        assertMoney(unitPrice, purchase.get("unitPrice"));
        assertMoney(total, purchase.get("totalPrice"));
    }

    @Then("{int} purchases should succeed and {int} should fail with {int} {string}")
    public void parallelResults(int succeeded, int failed, int status, String message) {
        List<Integer> codes = parallelResponses.stream().map(Response::statusCode).sorted().toList();
        List<Response> rejected = parallelResponses.stream().filter(r -> r.statusCode() != 201).toList();
        assertEquals(succeeded, parallelResponses.size() - rejected.size(), "Status codes: " + codes);
        assertEquals(failed, rejected.size(), "Status codes: " + codes);
        for (Response response : rejected) {
            assertEquals(status, response.statusCode(), "Status codes: " + codes);
            assertEquals(message, response.jsonPath().getString("message"));
        }
    }
}
