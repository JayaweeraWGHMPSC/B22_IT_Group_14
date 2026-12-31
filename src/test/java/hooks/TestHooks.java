package hooks;

import api.ApiClient;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import support.DriverFactory;
import support.TestContext;

/**
 * Cucumber lifecycle hooks:
 * - Launches Chrome only for @ui scenarios
 * - Captures and attaches a PNG screenshot on UI failure
 * - Cleans up API-created test records in reverse dependency order
 */
public class TestHooks {

    private final TestContext context;

    public TestHooks(TestContext context) {
        this.context = context;
    }

    @Before("@ui")
    public void setUpUi() {
        DriverFactory.getDriver();
    }

    @After("@ui")
    public void tearDownUi(Scenario scenario) {
        if (scenario.isFailed() && DriverFactory.hasDriver()) {
            byte[] screenshot = ((TakesScreenshot) DriverFactory.getDriver())
                    .getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", scenario.getName());
        }
        DriverFactory.quitDriver();
    }

    @After(order = 1)
    public void cleanUpTestData() {
        boolean hasData = !context.getCreatedSaleIds().isEmpty()
                || !context.getCreatedPlantIds().isEmpty()
                || !context.getCreatedSubCategoryIds().isEmpty()
                || !context.getCreatedMainCategoryIds().isEmpty();

        if (!hasData) {
            return;
        }

        String adminToken;
        try {
            adminToken = ApiClient.loginAdmin();
        } catch (Exception ignored) {
            return;
        }

        while (!context.getCreatedSaleIds().isEmpty()) {
            int id = context.getCreatedSaleIds().pop();
            ApiClient.tryDeleteQuietly(() -> ApiClient.deleteSale(adminToken, id));
        }
        while (!context.getCreatedPlantIds().isEmpty()) {
            int id = context.getCreatedPlantIds().pop();
            ApiClient.tryDeleteQuietly(() -> ApiClient.deletePlant(adminToken, id));
        }
        while (!context.getCreatedSubCategoryIds().isEmpty()) {
            int id = context.getCreatedSubCategoryIds().pop();
            ApiClient.tryDeleteQuietly(() -> ApiClient.deleteCategory(adminToken, id));
        }
        while (!context.getCreatedMainCategoryIds().isEmpty()) {
            int id = context.getCreatedMainCategoryIds().pop();
            ApiClient.tryDeleteQuietly(() -> ApiClient.deleteCategory(adminToken, id));
        }
    }
}
