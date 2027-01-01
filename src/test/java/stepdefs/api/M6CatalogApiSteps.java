package stepdefs.api;

import api.ApiClient;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import support.TestContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** API steps for the M6 Plant Catalog and Plant Details. Plants are created by the M4 steps. */
public class M6CatalogApiSteps {

    private final TestContext context;
    private final M4SalesApiSteps plants;
    private final Map<String, String> secondSubCategoryPlants = new HashMap<>();
    private final List<String> listedNames = new ArrayList<>();
    private final List<String> createdNames = new ArrayList<>();

    public M6CatalogApiSteps(TestContext context, M4SalesApiSteps plants) {
        this.context = context;
        this.plants = plants;
    }

    // ---------- helpers, also used by the UI steps ----------

    public String plantName(String key) {
        String name = secondSubCategoryPlants.getOrDefault(key, plants.plantName(key));
        assertNotNull(name, "Unknown plant: " + key);
        return name;
    }

    public int plantId(String key) {
        return context.getPlantId(plantName(key));
    }

    public int mainCategoryId() {
        return context.getCreatedMainCategoryIds().getFirst();
    }

    public String mainCategoryName() {
        return categoryName(mainCategoryId());
    }

    /** "Main > Sub", built from the Admin data and not from the catalog response being tested. */
    public String categoryPath(String key) {
        return mainCategoryName() + " > " + categoryName(subCategoryId(key));
    }

    public String categoryName(int id) {
        return ApiClient.getCategory(ApiClient.loginAdmin(), id).jsonPath().getString("data.name");
    }

    public List<String> subCategoryNames() {
        return context.getCreatedSubCategoryIds().stream().map(this::categoryName).sorted().toList();
    }

    public List<String> createdNamesInOrder() {
        return createdNames.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private int subCategoryId(String key) {
        return ApiClient.getPlant(ApiClient.loginAdmin(), plantId(key)).jsonPath().getInt("data.categoryId");
    }

    private void requestCatalog(Map<String, ?> query) {
        Response response = ApiClient.listPublicPlants(query);
        context.setLastResponse(response);
        assertEquals(200, response.statusCode(), response.asString());
    }

    private Map<String, Object> listedPlant(String key) {
        List<Map<String, Object>> content = context.getLastResponse().jsonPath().getList("data.content");
        return content.stream().filter(p -> p.get("name").equals(plantName(key))).findFirst()
                .orElseThrow(() -> new AssertionError(plantName(key) + " is not in the catalog page"));
    }

    // ---------- setup ----------

    @Given("these catalog plants exist under one main category:")
    public void catalogPlantsExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            createPlant(row.get("plant"), Double.parseDouble(row.get("price")), Integer.parseInt(row.get("stock")));
        }
    }

    private void createPlant(String key, double price, int stock) {
        plants.plantExists(key, price, stock);
        createdNames.add(plants.plantName(key));
    }

    @Given("the main category has {int} plants in total")
    public void mainCategoryHasPlants(int total) {
        for (int i = createdNames.size() + 1; i <= total; i++) {
            createPlant("Plant" + i, 5.00, 10);
        }
    }

    @Given("plant {string} exists in a second sub-category of the same main category")
    public void plantExistsInSecondSubCategory(String key) {
        String token = ApiClient.loginAdmin();
        String suffix = UUID.randomUUID().toString().substring(0, 5);

        Response category = ApiClient.createCategory(token, "T" + suffix, mainCategoryId());
        assertEquals(201, category.statusCode(), category.asString());
        int categoryId = category.jsonPath().getInt("data.id");
        context.rememberCategory("T" + suffix, categoryId, true);

        Response plant = ApiClient.createPlant(token, key + suffix, categoryId, 20.00, 10);
        assertEquals(201, plant.statusCode(), plant.asString());
        secondSubCategoryPlants.put(key, key + suffix);
        context.rememberPlant(key + suffix, plant.jsonPath().getInt("data.id"));
    }

    // ---------- requests ----------

    @When("I request the catalog without a token")
    public void requestCatalogWithoutToken() {
        context.setLastResponse(ApiClient.listPublicPlants(Map.of()));
    }

    @When("I request page {int} of the catalog for the main category")
    public void requestCatalogPage(int page) {
        requestCatalog(Map.of("categoryId", mainCategoryId(), "page", page));
        listedNames.addAll(context.getLastResponse().jsonPath().getList("data.content.name"));
    }

    @When("I filter the catalog by the main category")
    public void filterByMainCategory() {
        requestCatalog(Map.of("categoryId", mainCategoryId()));
    }

    @When("I filter the catalog by the sub-category of {string}")
    public void filterBySubCategory(String key) {
        requestCatalog(Map.of("categoryId", subCategoryId(key)));
    }

    @When("I request the public details of plant {string}")
    public void requestDetails(String key) {
        requestDetailsById(plantId(key));
    }

    @When("I request the public details of plant ID {int}")
    public void requestDetailsById(int id) {
        context.setLastResponse(ApiClient.getPublicPlant(id));
    }

    // ---------- checks ----------

    @Then("the catalog page should hold {int} plants")
    public void catalogPageHolds(int count) {
        Response response = context.getLastResponse();
        assertEquals(12, response.jsonPath().getInt("data.size"), "Plants per page");
        assertEquals(count, response.jsonPath().getList("data.content").size());
    }

    @Then("both pages together should list all {int} plants sorted by name")
    public void bothPagesListAllPlants(int total) {
        assertEquals(total, context.getLastResponse().jsonPath().getInt("data.totalElements"));
        assertEquals(createdNamesInOrder(), listedNames);
    }

    @Then("the catalog price of {string} should be written as {string}")
    public void priceIsWrittenAs(String key, String price) {
        // the raw text is checked because a parsed number would lose the trailing zero
        String body = ApiClient.listPublicPlants(Map.of("search", plantName(key))).asString();
        assertTrue(body.contains("\"price\":" + price + ","), body);
    }

    @Then("the catalog should show this stock information:")
    public void catalogShowsStock(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String key = row.get("plant");
            Map<String, Object> plant = listedPlant(key);
            assertEquals(row.get("stockStatus"), plant.get("stockStatus"), key);
            assertEquals(row.get("stockLabel"), plant.get("stockLabel"), key);
            assertEquals(Boolean.valueOf(row.get("canBuy")), plant.get("canBuy"), key);
            // an empty cell means the API must not reveal the quantity
            Object quantity = plant.get("availableQuantity");
            assertEquals(row.get("availableQuantity"), quantity == null ? null : quantity.toString(), key);
        }
    }

    @Then("the catalog should list only {string}")
    public void catalogListsOnly(String keys) {
        List<String> expected = Stream.of(keys.split(", ")).map(this::plantName)
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
        assertEquals(expected, context.getLastResponse().jsonPath().getList("data.content.name"));
    }

    @Then("the details should show {string} with price {string}, stock status {string} and its category path")
    public void detailsShow(String key, String price, String stockStatus) {
        Response response = context.getLastResponse();
        assertEquals(plantName(key), response.jsonPath().getString("data.name"));
        assertTrue(response.asString().contains("\"price\":" + price + ","), response.asString());
        assertEquals(categoryPath(key), response.jsonPath().getString("data.categoryPath"));
        assertEquals(stockStatus, response.jsonPath().getString("data.stockStatus"));
    }
}
