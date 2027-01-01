package stepdefs.api;

import api.ApiClient;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import support.TestContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** API steps for M3 (Plant Management). Login, category, plant setup and response steps are shared from M1 and M2. */
public class M3PlantApiSteps {

    private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final TestContext context;
    private final M2CategoryApiSteps categories;
    private final M1DashboardApiSteps plants;
    private final Map<String, List<String>> plantGroups = new HashMap<>();
    private String lastName;

    public M3PlantApiSteps(TestContext context, M2CategoryApiSteps categories, M1DashboardApiSteps plants) {
        this.context = context;
        this.categories = categories;
        this.plants = plants;
    }

    // ---------- helpers, also used by the UI steps ----------

    public static String randomName(int length) {
        return ThreadLocalRandom.current().ints(length, 0, LETTERS.length())
                .mapToObj(i -> String.valueOf(LETTERS.charAt(i))).collect(Collectors.joining());
    }

    /** "Snake Plant" gives for example "Snake Plant x7k2q", so old data never causes a duplicate name. */
    public static String uniqueName(String base) {
        return base + " " + randomName(5);
    }

    public String plantName(String key) {
        return plants.plantName(key);
    }

    public int plantId(String key) {
        return context.getPlantId(plantName(key));
    }

    /** Names of the plants made by "{int} plants with different prices exist under {string}", cheapest first. */
    public List<String> plantGroup(String subKey) {
        return plantGroups.get(subKey);
    }

    /** Finds a plant by its exact name. Returns null when it does not exist. */
    public static Integer findPlantId(String name) {
        JsonPath json = ApiClient.listPlants(ApiClient.loginAdmin(), Map.of("search", name, "size", 100)).jsonPath();
        List<String> names = json.getList("data.content.name");
        int index = names.indexOf(name);
        return index < 0 ? null : json.getInt("data.content[" + index + "].id");
    }

    private static String quoted(String text) {
        try {
            return new ObjectMapper().writeValueAsString(text);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    /** price and quantity are written into the JSON exactly as given. */
    private void create(String name, int categoryId, String price, String quantity) {
        lastName = name;
        Response response = ApiClient.createPlantJson(context.getActiveToken(), "{\"name\":" + quoted(name)
                + ",\"categoryId\":" + categoryId + ",\"price\":" + price + ",\"quantity\":" + quantity + "}");
        context.setLastResponse(response);
        if (response.statusCode() == 201) {
            context.rememberPlant(name, response.jsonPath().getInt("data.id"));
        }
    }

    private JsonPath lastJson() {
        return M1DashboardApiSteps.json(context.getLastResponse());
    }

    // ---------- setup ----------

    @Given("{int} plants with different prices exist under {string}")
    public void plantsWithDifferentPrices(int count, String subKey) {
        String token = ApiClient.loginAdmin();
        String prefix = "P" + randomName(6);
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            // price goes up while the name goes down, so sorting by name and by price give different orders
            String name = prefix + String.format("%02d", count - i + 1);
            Response response = ApiClient.createPlant(token, name, categories.getCategoryIdForKey(subKey), i, 10);
            assertEquals(201, response.statusCode(), response.asString());
            context.rememberPlant(name, response.jsonPath().getInt("data.id"));
            names.add(name);
        }
        plantGroups.put(subKey, names);
    }

    // ---------- create ----------

    @When("I create plant {string} under {string} with price {word} and quantity {word}")
    public void createNamedPlant(String base, String categoryKey, String price, String quantity) {
        create(uniqueName(base), categories.getCategoryIdForKey(categoryKey), price, quantity);
    }

    @When("I create a plant with an empty body")
    public void createWithEmptyBody() {
        context.setLastResponse(ApiClient.createPlantJson(context.getActiveToken(), "{}"));
    }

    @When("I create a plant under {string} with a name of {int} characters")
    public void createWithNameLength(String categoryKey, int length) {
        create(randomName(length), categories.getCategoryIdForKey(categoryKey), "12.5", "10");
    }

    @When("I create a plant under {string} with a name of {int} emoji")
    public void createWithEmojiName(String categoryKey, int count) {
        String name = ThreadLocalRandom.current().ints(count, 0x1F600, 0x1F640)
                .mapToObj(Character::toString).collect(Collectors.joining());
        create(name, categories.getCategoryIdForKey(categoryKey), "5", "1");
    }

    @When("I create a plant under {string} with the upper case name of {string}")
    public void createWithUpperCaseName(String categoryKey, String plantKey) {
        create(plantName(plantKey).toUpperCase(), categories.getCategoryIdForKey(categoryKey), "12.5", "10");
    }

    @When("I create a plant under {string} named like {string} but with {string} written as {string}")
    public void createWithAccent(String categoryKey, String plantKey, String plain, String accented) {
        create(plantName(plantKey).replace(plain, accented), categories.getCategoryIdForKey(categoryKey), "5", "1");
    }

    // ---------- update and delete ----------

    @When("I update plant {string} under {string} to price {double} and quantity {int}")
    public void updatePlant(String plantKey, String categoryKey, double price, int quantity) {
        context.setLastResponse(ApiClient.updatePlant(context.getActiveToken(), plantId(plantKey),
                plantName(plantKey), categories.getCategoryIdForKey(categoryKey), price, quantity));
    }

    @When("I delete plant {string} via API")
    public void deletePlant(String plantKey) {
        context.setLastResponse(ApiClient.deletePlant(context.getActiveToken(), plantId(plantKey)));
    }

    // ---------- list ----------

    private void list(Map<String, ?> query) {
        Map<String, Object> params = new LinkedHashMap<>(query);
        context.setLastResponse(ApiClient.listPlants(context.getActiveToken(), params));
    }

    @When("I request the plant list")
    public void requestList() {
        list(Map.of());
    }

    @When("I request the plant list with search {string}")
    public void requestListWithSearch(String text) {
        list(Map.of("search", text, "size", 100));
    }

    @When("I request the plant list for category {string}")
    public void requestListForCategory(String categoryKey) {
        list(Map.of("categoryId", categories.getCategoryIdForKey(categoryKey)));
    }

    @When("I request the plant list for category {string} sorted by price descending")
    public void requestListByPriceDesc(String categoryKey) {
        list(Map.of("categoryId", categories.getCategoryIdForKey(categoryKey), "sortBy", "price", "sortDir", "desc"));
    }

    // ---------- checks ----------

    @Then("the plant in the response should have the requested name, price {string} and quantity {int}")
    public void plantInResponse(String price, int quantity) {
        JsonPath json = lastJson();
        assertEquals(lastName, json.getString("data.name"));
        assertPriceAndQuantity(json, price, quantity);
    }

    @Then("the updated plant should have price {string} and quantity {int}")
    public void updatedPlant(String price, int quantity) {
        assertPriceAndQuantity(lastJson(), price, quantity);
    }

    private static void assertPriceAndQuantity(JsonPath json, String price, int quantity) {
        // BigDecimal keeps the decimals, so 12.5 is not equal to 12.50 here
        assertEquals(new BigDecimal(price), json.get("data.price"), "Price");
        assertEquals(quantity, json.getInt("data.quantity"), "Quantity");
    }

    @Then("the plant in the response should have low stock {word}")
    public void lowStock(String expected) {
        assertEquals(Boolean.parseBoolean(expected), lastJson().getBoolean("data.lowStock"));
    }

    @Then("the plant in the response should be in category {string} under {string}")
    public void plantCategory(String subKey, String mainKey) {
        JsonPath json = lastJson();
        assertEquals(categories.getCategoryNameForKey(subKey), json.getString("data.categoryName"));
        assertEquals(categories.getCategoryNameForKey(mainKey), json.getString("data.parentCategoryName"));
    }

    @Then("plant {string} should still exist via API")
    public void plantStillExists(String plantKey) {
        assertEquals(200, ApiClient.getPlant(ApiClient.loginAdmin(), plantId(plantKey)).statusCode());
    }

    @Then("the requested plant should not exist")
    public void requestedPlantDoesNotExist() {
        assertNull(findPlantId(lastName), lastName + " was created");
    }

    @Then("the response should have a message for the {string} field")
    public void responseHasFieldMessage(String field) {
        String message = context.getLastResponse().jsonPath().getString("errors." + field);
        assertTrue(message != null && !message.isBlank(),
                "No message for " + field + ". Body: " + context.getLastResponse().asString());
    }

    @Then("the plant list should hold {int} plants with page size {int}")
    public void listSize(int count, int size) {
        JsonPath json = lastJson();
        assertEquals(size, json.getInt("data.size"));
        assertEquals(count, json.getList("data.content").size());
    }

    @Then("the plant list should be sorted by name ascending")
    public void listSortedByName() {
        List<String> names = lastJson().getList("data.content.name");
        assertFalse(names.isEmpty(), "The list is empty");
        assertEquals(names.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), names);
    }

    @Then("the plant list should be sorted by price descending")
    public void listSortedByPriceDesc() {
        List<BigDecimal> prices = lastJson().getList("data.content.price", BigDecimal.class);
        assertTrue(prices.stream().distinct().count() > 1, "Different prices are needed to check the sort");
        assertEquals(prices.stream().sorted(Comparator.reverseOrder()).toList(), prices);
    }

    @Then("every plant of {string} should be on exactly one page of the plant list")
    public void everyPlantOnOnePage(String subKey) {
        List<String> names = new ArrayList<>();
        int page = 1;
        int totalPages;
        do {
            JsonPath json = ApiClient.listPlants(context.getActiveToken(),
                    Map.of("categoryId", categories.getCategoryIdForKey(subKey), "page", page)).jsonPath();
            names.addAll(json.getList("data.content.name"));
            totalPages = json.getInt("data.totalPages");
        } while (page++ < totalPages);
        assertEquals(plantGroup(subKey).stream().sorted().toList(), names.stream().sorted().toList());
    }

    @Then("the plant list should contain {string}")
    public void listContains(String plantKey) {
        List<String> names = lastJson().getList("data.content.name");
        assertTrue(names.contains(plantName(plantKey)), plantName(plantKey) + " is missing from " + names);
    }

    @Then("the plant list should contain only {string}")
    public void listContainsOnly(String plantKeys) {
        List<String> expected = List.of(plantKeys.split(", ")).stream().map(this::plantName).sorted().toList();
        List<String> names = lastJson().getList("data.content.name");
        assertEquals(expected, names.stream().sorted().toList());
    }

    @Then("every listed plant name should contain {string} ignoring case")
    public void everyNameContains(String text) {
        List<String> names = lastJson().getList("data.content.name");
        assertTrue(names.stream().allMatch(n -> n.toLowerCase().contains(text.toLowerCase())), names.toString());
    }
}
