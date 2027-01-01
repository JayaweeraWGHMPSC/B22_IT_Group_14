package api;

import config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.HashMap;
import java.util.Map;

/**
 * Reusable Rest Assured helper for authentication, API requests,
 * test data setup, and cleanup.
 */
public final class ApiClient {

    private ApiClient() {
    }

    public static RequestSpecification baseSpec() {
        return RestAssured.given()
                .baseUri(ConfigReader.baseUrl())
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON);
    }

    public static RequestSpecification authSpec(String token) {
        if (token == null || token.isBlank()) {
            return baseSpec();
        }
        return baseSpec().header("Authorization", "Bearer " + token);
    }

    public static String loginAdmin() {
        return login("/api/admin/auth/login", ConfigReader.adminUsername(), ConfigReader.adminPassword());
    }

    public static String loginClient() {
        return login("/api/client/public/auth/login", ConfigReader.clientUsername(), ConfigReader.clientPassword());
    }

    public static String login(String endpoint, String username, String password) {
        Map<String, Object> body = Map.of("username", username, "password", password);
        Response response = baseSpec()
                .body(body)
                .when()
                .post(endpoint)
                .then()
                .statusCode(200)
                .extract()
                .response();
        String token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Login succeeded but data.token was empty for " + endpoint);
        }
        return token;
    }

    public static Response createCategory(String token, String name, Integer parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return authSpec(token).body(body).when().post("/api/admin/categories");
    }

    public static Response updateCategory(String token, int id, String name, Integer parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        return authSpec(token).body(body).when().put("/api/admin/categories/{id}", id);
    }

    public static Response getCategory(String token, int id) {
        return authSpec(token).when().get("/api/admin/categories/{id}", id);
    }

    public static Response listCategories(String token, Map<String, ?> queryParams) {
        RequestSpecification spec = authSpec(token);
        if (queryParams != null && !queryParams.isEmpty()) {
            spec.queryParams(queryParams);
        }
        return spec.when().get("/api/admin/categories");
    }

    public static Response deleteCategory(String token, int id) {
        return authSpec(token).when().delete("/api/admin/categories/{id}", id);
    }

    public static Response createPlant(String token, String name, int categoryId, double price, int quantity) {
        Map<String, Object> body = Map.of(
                "name", name,
                "categoryId", categoryId,
                "price", price,
                "quantity", quantity
        );
        return authSpec(token).body(body).when().post("/api/admin/plants");
    }

    public static Response getPublicPlant(int plantId) {
        return baseSpec().when().get("/api/client/public/plants/{id}", plantId);
    }

    public static Response deletePlant(String token, int id) {
        return authSpec(token).when().delete("/api/admin/plants/{id}", id);
    }

    public static Response deleteSale(String token, int id) {
        return authSpec(token).when().delete("/api/admin/sales/{id}", id);
    }

    public static Response registerClient(String fullName, String email, String username, String password) {
        Map<String, Object> body = Map.of(
                "fullName", fullName,
                "email", email,
                "username", username,
                "password", password,
                "confirmPassword", password
        );
        return baseSpec().body(body).when().post("/api/client/public/auth/register");
    }

    public static Response clientLoginRaw(String username, String password) {
        Map<String, Object> body = Map.of("username", username, "password", password);
        return baseSpec().body(body).when().post("/api/client/public/auth/login");
    }

    public static Response purchasePlant(String clientToken, int plantId, int quantity) {
        Map<String, Object> body = Map.of("plantId", plantId, "quantity", quantity);
        return authSpec(clientToken).body(body).when().post("/api/client/purchases");
    }

    public static int findCategoryCount(String adminToken) {
        Response response = listCategories(adminToken, Map.of("page", 1, "size", 1));
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Unable to read category count: " + response.asString());
        }
        Integer total = response.jsonPath().get("data.totalElements");
        if (total == null) {
            total = response.jsonPath().get("data.total");
        }
        if (total == null) {
            total = response.jsonPath().get("data.totalItems");
        }
        if (total == null) {
            throw new IllegalStateException("Could not determine total category count from response: " + response.asString());
        }
        return total;
    }

    public static Response sell(String token, Map<String, ?> body) {
        return authSpec(token).body(body).when().post("/api/admin/sales");
    }

    public static Response listSales(String token, Map<String, ?> query) {
        return authSpec(token).queryParams(query).when().get("/api/admin/sales");
    }

    public static Response plantsInStock(String token) {
        return authSpec(token).when().get("/api/admin/plants/in-stock");
    }

    public static Response getPlant(String token, int id) {
        return authSpec(token).when().get("/api/admin/plants/{id}", id);
    }

    // ---------- M1: Dashboard and User Management ----------

    public static Response getDashboardSummary(String token) {
        return authSpec(token).when().get("/api/admin/dashboard/summary");
    }

    /** path examples: "users", "sales", "plants", "categories/main". */
    public static Response getAdminList(String token, String path, Map<String, ?> queryParams) {
        return authSpec(token).queryParams(queryParams).when().get("/api/admin/" + path);
    }

    public static Response listUsers(String token, Map<String, ?> queryParams) {
        return getAdminList(token, "users", queryParams);
    }

    public static Response activateUser(String token, int id) {
        return authSpec(token).when().patch("/api/admin/users/{id}/activate", id);
    }

    public static Response deactivateUser(String token, int id) {
        return authSpec(token).when().patch("/api/admin/users/{id}/deactivate", id);
    }

    public static Response createSale(String adminToken, int plantId, int quantity) {
        return authSpec(adminToken).body(Map.of("plantId", plantId, "quantity", quantity))
                .when().post("/api/admin/sales");
    }

    public static Response getMyPurchases(String clientToken) {
        return authSpec(clientToken).when().get("/api/client/purchases");
    }

    public static Response adminLoginRaw(String username, String password) {
        return baseSpec().body(Map.of("username", username, "password", password))
                .when().post("/api/admin/auth/login");
    }

    // ---------- M3: Plant Management ----------

    /** Takes the JSON as text so tests can send missing fields, 2.5, 10.500 or "7.00" exactly as written. */
    public static Response createPlantJson(String token, String json) {
        return authSpec(token).contentType("application/json; charset=UTF-8").body(json)
                .when().post("/api/admin/plants");
    }

    public static Response updatePlant(String token, int id, String name, int categoryId, double price, int quantity) {
        return authSpec(token)
                .body(Map.of("name", name, "categoryId", categoryId, "price", price, "quantity", quantity))
                .when().put("/api/admin/plants/{id}", id);
    }

    public static Response listPlants(String token, Map<String, ?> queryParams) {
        return getAdminList(token, "plants", queryParams);
    }

    // ---------- M6: Plant Catalog ----------

    /** The catalog is public, so no token is sent. */
    public static Response listPublicPlants(Map<String, ?> query) {
        return baseSpec().queryParams(query).when().get("/api/client/public/plants");
    }

    // ---------- M6: Buy Plant ----------

    /**
     * Registers with the header the web page sends. Without it the app creates an account
     * that cannot log in (BUG_M5_001 in the Group 14 final report).
     */
    public static Response registerClientLikeWebPage(String fullName, String email, String username, String password) {
        Map<String, Object> body = Map.of("fullName", fullName, "email", email, "username", username,
                "password", password, "confirmPassword", password);
        return baseSpec().header("X-Requested-With", "XMLHttpRequest").body(body)
                .when().post("/api/client/public/auth/register");
    }

    public static Response getBuyInfo(String clientToken, int plantId) {
        return authSpec(clientToken).when().get("/api/client/plants/{id}/buy-info", plantId);
    }

    /** Takes the raw body, so a test can leave the quantity out or send a decimal. */
    public static Response purchase(String token, Map<String, ?> body) {
        return authSpec(token).body(body).when().post("/api/client/purchases");
    }

    // ---------- M5: Registration, Health and General Request Errors ----------

    public static final String REGISTER_PATH = "/api/client/public/auth/register";

    /** Takes the raw body, so a test can leave fields out or add extra ones. */
    public static Response register(Map<String, ?> body) {
        return baseSpec().body(body).when().post(REGISTER_PATH);
    }

    /** Sends the text exactly as given, for malformed JSON and wrong Content-Type tests. */
    public static Response registerRaw(String contentType, String body) {
        return RestAssured.given().baseUri(ConfigReader.baseUrl())
                .contentType(contentType).accept(ContentType.JSON)
                .body(body).when().post(REGISTER_PATH);
    }

    /** Sends a request with no body. A null token sends no Authorization header. */
    public static Response send(String method, String path, String token) {
        return authSpec(token).when().request(method, path);
    }

    public static void tryDeleteQuietly(Runnable action) {
        try {
            action.run();
        } catch (Exception ignored) {
            // Cleanup is best-effort so real assertion failures are never masked.
        }
    }
}
