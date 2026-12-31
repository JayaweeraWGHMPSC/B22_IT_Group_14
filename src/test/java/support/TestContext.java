package support;

import io.restassured.response.Response;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-scenario state injected by cucumber-picocontainer.
 * Tracks created resources so TestHooks can clean them up in reverse dependency order
 * (sales -> plants -> sub-categories -> main categories).
 */
public class TestContext {

    private String activeToken;
    private Response lastResponse;

    private final Map<String, Integer> categoryIdsByName = new HashMap<>();
    private final Map<String, Integer> plantIdsByName = new HashMap<>();

    private final Deque<Integer> createdSaleIds = new ArrayDeque<>();
    private final Deque<Integer> createdPlantIds = new ArrayDeque<>();
    private final Deque<Integer> createdSubCategoryIds = new ArrayDeque<>();
    private final Deque<Integer> createdMainCategoryIds = new ArrayDeque<>();

    private Integer lastCreatedCategoryId;
    private String lastCreatedCategoryName;
    private Integer lastCreatedPlantId;
    private Integer lastInitialStock;
    private String registeredUsername;
    private String registeredPassword;

    public String getActiveToken() {
        return activeToken;
    }

    public void setActiveToken(String activeToken) {
        this.activeToken = activeToken;
    }

    public Response getLastResponse() {
        return lastResponse;
    }

    public void setLastResponse(Response lastResponse) {
        this.lastResponse = lastResponse;
    }

    public void rememberCategory(String name, int id, boolean isSubCategory) {
        categoryIdsByName.put(name, id);
        lastCreatedCategoryId = id;
        lastCreatedCategoryName = name;
        if (isSubCategory) {
            createdSubCategoryIds.push(id);
        } else {
            createdMainCategoryIds.push(id);
        }
    }

    public Integer getCategoryId(String name) {
        return categoryIdsByName.get(name);
    }

    public void forgetCategoryIdForCleanup(int id) {
        createdSubCategoryIds.remove(id);
        createdMainCategoryIds.remove(id);
    }

    public void rememberPlant(String name, int id) {
        plantIdsByName.put(name, id);
        lastCreatedPlantId = id;
        createdPlantIds.push(id);
    }

    public Integer getPlantId(String name) {
        return plantIdsByName.get(name);
    }

    public void rememberSale(int id) {
        createdSaleIds.push(id);
    }

    public Deque<Integer> getCreatedSaleIds() {
        return createdSaleIds;
    }

    public Deque<Integer> getCreatedPlantIds() {
        return createdPlantIds;
    }

    public Deque<Integer> getCreatedSubCategoryIds() {
        return createdSubCategoryIds;
    }

    public Deque<Integer> getCreatedMainCategoryIds() {
        return createdMainCategoryIds;
    }

    public Integer getLastCreatedCategoryId() {
        return lastCreatedCategoryId;
    }

    public String getLastCreatedCategoryName() {
        return lastCreatedCategoryName;
    }

    public Integer getLastCreatedPlantId() {
        return lastCreatedPlantId;
    }

    public Integer getLastInitialStock() {
        return lastInitialStock;
    }

    public void setLastInitialStock(Integer lastInitialStock) {
        this.lastInitialStock = lastInitialStock;
    }

    public String getRegisteredUsername() {
        return registeredUsername;
    }

    public void setRegisteredUsername(String registeredUsername) {
        this.registeredUsername = registeredUsername;
    }

    public String getRegisteredPassword() {
        return registeredPassword;
    }

    public void setRegisteredPassword(String registeredPassword) {
        this.registeredPassword = registeredPassword;
    }
}
