package stepdefs.api;

import api.ApiClient;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.Db;
import support.TestContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class M4SalesApiSteps {

    private final TestContext context;
    private final Map<String, String> plantNames = new HashMap<>();
    private Integer subCategoryId;
    private int lastSaleId;

    public M4SalesApiSteps(TestContext context) {
        this.context = context;
    }

    // ---------- helpers, also used by the UI steps ----------

    public String plantName(String key) {
        return plantNames.get(key);
    }

    public int plantId(String key) {
        return context.getPlantId(plantName(key));
    }

    public int stockOf(String key) {
        Response response = ApiClient.getPlant(ApiClient.loginAdmin(), plantId(key));
        return response.jsonPath().getInt("data.quantity");
    }

    public int lastSaleId() {
        return lastSaleId;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 5);
    }

    private int subCategory(String token) {
        if (subCategoryId == null) {
            String main = "M" + shortId();
            int mainId = ApiClient.createCategory(token, main, null).jsonPath().getInt("data.id");
            context.rememberCategory(main, mainId, false);

            String sub = "S" + shortId();
            subCategoryId = ApiClient.createCategory(token, sub, mainId).jsonPath().getInt("data.id");
            context.rememberCategory(sub, subCategoryId, true);
        }
        return subCategoryId;
    }

    private void remember(Response response) {
        if (response.statusCode() == 201) {
            lastSaleId = response.jsonPath().getInt("data.id");
            context.rememberSale(lastSaleId);
        }
    }

    // For sales made on the page, where the test does not see the sale ID.
    public void rememberSalesForCleanup() {
        String token = ApiClient.loginAdmin();
        for (String name : plantNames.values()) {
            List<Integer> ids = ApiClient.listSales(token, Map.of("search", name, "size", 100))
                    .jsonPath().getList("data.content.id");
            ids.stream().filter(id -> !context.getCreatedSaleIds().contains(id)).forEach(context::rememberSale);
        }
    }

    // ---------- setup ----------

    @Given("plant {string} exists with price {double} and stock {int}")
    public void plantExists(String key, double price, int stock) {
        String token = ApiClient.loginAdmin();
        String name = key + shortId();
        Response response = ApiClient.createPlant(token, name, subCategory(token), price, stock);
        assertEquals(201, response.statusCode(), response.asString());
        plantNames.put(key, name);
        context.rememberPlant(name, response.jsonPath().getInt("data.id"));
    }

    @Given("the Admin has sold {int} of {string}")
    public void adminHasSold(int quantity, String key) {
        Response response = ApiClient.sell(ApiClient.loginAdmin(),
                Map.of("plantId", plantId(key), "quantity", quantity));
        assertEquals(201, response.statusCode(), response.asString());
        remember(response);
    }

    @Given("the Admin has made {int} sales of {string}")
    public void adminHasMadeSales(int count, String key) {
        IntStream.range(0, count).forEach(i -> adminHasSold(1, key));
    }

    @Given("the Client has bought {int} of {string}")
    public void clientHasBought(int quantity, String key) {
        Response response = ApiClient.purchasePlant(ApiClient.loginClient(), plantId(key), quantity);
        assertEquals(201, response.statusCode(), response.asString());
        remember(response);
    }

    @Given("that sale happened at {string} UTC")
    public void saleHappenedAt(String utcTime) {
        Db.setSoldAt(lastSaleId, utcTime);
    }

    // ---------- requests ----------

    @When("I sell {int} of {string} via API")
    public void sellViaApi(int quantity, String key) {
        send(Map.of("plantId", plantId(key), "quantity", quantity));
    }

    @When("I sell a decimal quantity {double} of {string} via API")
    public void sellDecimal(double quantity, String key) {
        send(Map.of("plantId", plantId(key), "quantity", quantity));
    }

    @When("I sell the large quantity {long} of {string} via API")
    public void sellLargeQuantity(long quantity, String key) {
        send(Map.of("plantId", plantId(key), "quantity", quantity));
    }

    @When("I send a sale with an empty body")
    public void sellEmptyBody() {
        send(Map.of());
    }

    @When("I sell 1 of the plant ID {int} via API")
    public void sellUnknownPlant(int id) {
        send(Map.of("plantId", id, "quantity", 1));
    }

    private void send(Map<String, ?> body) {
        Response response = ApiClient.sell(context.getActiveToken(), body);
        context.setLastResponse(response);
        remember(response);
    }

    @When("I request the sales list")
    public void requestSales() {
        context.setLastResponse(ApiClient.listSales(context.getActiveToken(), Map.of()));
    }

    @When("I request the sales list from {string} to {string}")
    public void requestSalesBetween(String from, String to) {
        context.setLastResponse(ApiClient.listSales(context.getActiveToken(),
                Map.of("soldFrom", from, "soldTo", to)));
    }

    @When("I delete that sale via API")
    public void deleteThatSale() {
        context.setLastResponse(ApiClient.deleteSale(context.getActiveToken(), lastSaleId));
    }

    // ---------- checks ----------

    @Then("the sale should show plant {string}, quantity {int}, unit price {double}, total {double}, customer Admin")
    public void saleShouldShow(String key, int quantity, double unitPrice, double total) {
        Response response = context.getLastResponse();
        assertEquals(plantName(key), response.jsonPath().getString("data.plantName"));
        assertEquals(quantity, response.jsonPath().getInt("data.quantity"));
        assertEquals(unitPrice, response.jsonPath().getDouble("data.unitPrice"));
        assertEquals(total, response.jsonPath().getDouble("data.totalPrice"));
        assertEquals("Admin", response.jsonPath().getString("data.customer"));
        assertEquals("ADMIN", response.jsonPath().getString("data.customerType"));
        assertTrue(response.jsonPath().getString("data.soldDate").endsWith("Z"));
    }

    @Then("the response should have an error for the quantity field")
    public void quantityHasError() {
        Response response = context.getLastResponse();
        assertNotNull(response.jsonPath().getString("errors.quantity"), "No quantity error: " + response.asString());
    }

    @Then("the sale total should be {double}")
    public void saleTotalShouldBe(double total) {
        assertEquals(total, context.getLastResponse().jsonPath().getDouble("data.totalPrice"));
    }

    @Then("plant {string} should have {int} in stock")
    public void plantShouldHaveStock(String key, int stock) {
        assertEquals(stock, stockOf(key));
    }

    @Then("plant {string} should not be in the in-stock list")
    public void notInStockList(String key) {
        List<String> names = ApiClient.plantsInStock(context.getActiveToken()).jsonPath().getList("data.name");
        assertFalse(names.contains(plantName(key)), "Still listed: " + plantName(key));
    }

    @Then("listing sales with the current token should return {int}")
    public void listingShouldReturn(int status) {
        assertEquals(status, ApiClient.listSales(context.getActiveToken(), Map.of()).statusCode());
    }

    @Then("the list should hold 10 sales, newest first, each with the right total")
    public void listShouldBeNewestFirst() {
        List<Map<String, Object>> sales = context.getLastResponse().jsonPath().getList("data.content");
        assertEquals(10, sales.size());
        for (int i = 0; i < sales.size(); i++) {
            Map<String, Object> sale = sales.get(i);
            double unitPrice = ((Number) sale.get("unitPrice")).doubleValue();
            double total = ((Number) sale.get("totalPrice")).doubleValue();
            assertEquals(unitPrice * (int) sale.get("quantity"), total, 0.001);
            assertTrue(sale.get("soldDate").toString().endsWith("Z"));
            if (i > 0) {
                String previous = sales.get(i - 1).get("soldDate").toString();
                assertTrue(java.time.Instant.parse(previous)
                        .compareTo(java.time.Instant.parse(sale.get("soldDate").toString())) >= 0);
            }
        }
    }

    @Then("the list should include customers {string} and {string}")
    public void listShouldIncludeCustomers(String first, String second) {
        List<String> customers = context.getLastResponse().jsonPath().getList("data.content.customer");
        assertTrue(customers.containsAll(List.of(first, second)), "Customers: " + customers);
    }

    @Then("filtering {string} sales by customer type {word} should return only {string}")
    public void filterByCustomerType(String key, String type, String customers) {
        Response response = ApiClient.listSales(context.getActiveToken(),
                Map.of("search", plantName(key), "customerType", type));
        assertEquals(200, response.statusCode(), response.asString());
        List<String> found = response.jsonPath().getList("data.content.customer");
        assertEquals(List.of(customers.split(",")), found.stream().distinct().sorted().toList());
    }

    @Then("that sale should be in the list: {word}")
    public void saleInList(String expected) {
        List<Integer> ids = context.getLastResponse().jsonPath().getList("data.content.id");
        assertEquals(expected.equals("yes"), ids.contains(lastSaleId), "Sales returned: " + ids);
    }

    @Then("that sale should have sold date {string}")
    public void saleHasSoldDate(String utcDate) {
        assertEquals(utcDate, context.getLastResponse().jsonPath()
                .getString("data.content.find { it.id == " + lastSaleId + " }.soldDate"));
    }

    @Then("that sale should no longer be listed")
    public void saleGone() {
        List<Integer> ids = ApiClient.listSales(context.getActiveToken(), Map.of("size", 100))
                .jsonPath().getList("data.content.id");
        assertFalse(ids.contains(lastSaleId));
    }

    // The 500 does not show up on every attempt, so the race is run on a few sales.
    @Then("deleting a sale of {int} {string} {int} times at once should succeed once and give {string} to the rest")
    public void deleteAtOnce(int quantity, String key, int requests, String message) {
        String token = context.getActiveToken();
        int stock = stockOf(key);
        for (int round = 1; round <= 5; round++) {
            adminHasSold(quantity, key);
            int saleId = lastSaleId;
            List<CompletableFuture<Response>> calls = IntStream.range(0, requests)
                    .mapToObj(i -> CompletableFuture.supplyAsync(() -> ApiClient.deleteSale(token, saleId)))
                    .toList();
            List<Response> responses = calls.stream().map(CompletableFuture::join).toList();
            List<Integer> codes = responses.stream().map(Response::statusCode).sorted().toList();

            assertEquals(stock, stockOf(key), "Stock should be restored once, got " + codes);
            assertEquals(1, codes.stream().filter(c -> c == 200 || c == 204).count(), "Round " + round + ": " + codes);
            for (Response response : responses) {
                if (response.statusCode() >= 300) {
                    assertEquals(404, response.statusCode(), "Round " + round + ": " + codes);
                    assertEquals(message, response.jsonPath().getString("message"));
                }
            }
        }
    }
}
