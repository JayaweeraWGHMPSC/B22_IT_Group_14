package stepdefs.ui;

import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import pages.BuyPlantPage;
import pages.ClientHeader;
import pages.ClientLoginPage;
import pages.MyPurchasesPage;
import pages.PlantDetailsPage;
import stepdefs.api.M4SalesApiSteps;
import stepdefs.api.M6PurchaseApiSteps;
import support.DriverFactory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI steps for M6 Buy Plant and My Purchases. Typing and checking the quantity is shared with the M4 steps. */
public class M6PurchaseUiSteps {

    private static final String YELLOW = "255, 243, 205";

    private final M4SalesApiSteps plants;
    private final M6PurchaseApiSteps purchasesApi;
    private final Set<String> confirmedPlants = new HashSet<>();

    public M6PurchaseUiSteps(M4SalesApiSteps plants, M6PurchaseApiSteps purchasesApi) {
        this.plants = plants;
        this.purchasesApi = purchasesApi;
    }

    private static WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private BuyPlantPage buy() {
        return new BuyPlantPage(driver());
    }

    private MyPurchasesPage purchases() {
        return new MyPurchasesPage(driver());
    }

    /** Runs before the shared cleanup in TestHooks (order 1), which deletes the remembered sales. */
    @After(value = "@ui and @m6", order = 100)
    public void rememberPurchasesMadeOnThePage() {
        confirmedPlants.forEach(purchasesApi::rememberSalesForCleanup);
    }

    // ---------- Buy Plant ----------

    @When("I open the Buy page of {string}")
    public void openBuyPage(String key) {
        buy().open(plants.plantId(key));
    }

    @Then("the page title should be {string} and the card should show {string}, Unit Price {string} and Available Stock {string}")
    public void buyCardShows(String title, String key, String unitPrice, String stock) {
        assertEquals(title, buy().title());
        assertEquals(plants.plantName(key), buy().plantName());
        assertEquals(unitPrice, buy().fact("Unit Price"));
        assertEquals(stock, buy().fact("Available Stock"));
    }

    @Then("the card should have the buttons {string} and {string}")
    public void buyCardButtons(String confirm, String cancel) {
        assertEquals(confirm, buy().confirmText());
        assertEquals(cancel, buy().cancelText());
    }

    @Then("the quantity should be {string} and the Total Price {string}")
    public void quantityAndTotal(String quantity, String total) {
        assertEquals(quantity, buy().quantity());
        buy().waitForTotal(total);
    }

    @Then("the Total Price should be {string}")
    public void totalPrice(String total) {
        buy().waitForTotal(total);
    }

    @When("I confirm the purchase of {string}")
    public void confirmPurchase(String key) {
        confirmedPlants.add(key);
        buy().clickConfirm();
    }

    @Then("a yellow banner in the card should say {string}")
    public void outOfStockBanner(String message) {
        assertEquals(message, buy().outOfStockMessage());
        String color = buy().outOfStockColor();
        assertTrue(color.contains(YELLOW), "Banner colour is " + color);
    }

    @Then("the Confirm Purchase button should be disabled")
    public void confirmDisabled() {
        assertFalse(buy().isConfirmEnabled());
    }

    @Then("the Buy page of {string} should now show Available Stock {string}")
    public void stockReloaded(String key, String stock) {
        buy().waitForAvailableStock(stock);
        assertTrue(buy().getCurrentUrl().endsWith("/client/plants/" + plants.plantId(key) + "/buy"), buy().getCurrentUrl());
    }

    @Then("the Buy page should only say {string} with the button {string}")
    public void plantNotFound(String message, String button) {
        assertEquals(message, buy().notFoundMessage());
        assertEquals(button, buy().backButtonText());
        assertFalse(buy().isCardShown(), "The Buy card is still shown");
    }

    @When("I click Cancel on the Buy page")
    public void cancelPurchase() {
        buy().clickCancel();
    }

    @Then("the Plant Details page of {string} should open")
    public void detailsOpen(String key) {
        PlantDetailsPage details = new PlantDetailsPage(driver());
        details.waitUntilShown();
        assertEquals(plants.plantName(key), details.heading());
        assertTrue(details.getCurrentUrl().endsWith("/client/plants/" + plants.plantId(key)), details.getCurrentUrl());
    }

    // ---------- My Purchases ----------

    @When("I open My Purchases")
    public void openMyPurchases() {
        purchases().open();
    }

    @Then("the My Purchases page should open")
    public void myPurchasesOpens() {
        assertEquals("My Purchases", purchases().title());
    }

    @Then("the newest purchase should be {string}, quantity {int}, unit price {string}, total {string}")
    public void newestPurchase(String key, int quantity, String unitPrice, String total) {
        purchases().waitForRows(rows -> !rows.isEmpty() && rows.get(0).plant().equals(plants.plantName(key)));
        MyPurchasesPage.Row row = purchases().rows().get(0);
        assertEquals(String.valueOf(quantity), row.quantity());
        assertEquals(unitPrice, row.unitPrice());
        assertEquals(total, row.total());
    }

    @Then("the newest purchases should be {string} in this order")
    public void newestPurchases(String keys) {
        List<String> expected = Stream.of(keys.split(", ")).map(plants::plantName).toList();
        purchases().waitForRows(rows -> rows.stream().limit(expected.size())
                .map(MyPurchasesPage.Row::plant).toList().equals(expected));
    }

    /** Opens the page again and waits for real rows, because the table first shows a "Loading…" row. */
    @Then("the loaded purchases should not include {string}")
    public void purchasesDoNotInclude(String key) {
        purchases().open();
        List<String> shown = purchases().rows().stream().map(MyPurchasesPage.Row::plant).toList();
        assertFalse(shown.contains(plants.plantName(key)), "My Purchases shows " + shown);
    }

    @Then("the purchases table should have the columns {string}")
    public void columns(String columns) {
        assertEquals(List.of(columns.split(", ")), purchases().headers());
    }

    @Then("only the headers {string} should be clickable")
    public void clickableHeaders(String headers) {
        assertEquals(List.of(headers.split(", ")), purchases().sortableHeaders());
    }

    @When("I click the purchases header {string}")
    public void clickHeader(String header) {
        purchases().clickHeader(header);
    }

    @Then("the purchases should be sorted by {string} {word}")
    public void sortedBy(String header, String direction) {
        Comparator<MyPurchasesPage.Row> ascending = switch (header) {
            case "Plant" -> Comparator.comparing(MyPurchasesPage.Row::plant, String.CASE_INSENSITIVE_ORDER);
            case "Quantity" -> Comparator.comparing(r -> number(r.quantity()));
            case "Total Price" -> Comparator.comparing(r -> number(r.total()));
            case "Purchase Date" -> Comparator.comparing(r -> Instant.parse(r.utcDate()));
            default -> throw new IllegalArgumentException("Unknown header: " + header);
        };
        Comparator<MyPurchasesPage.Row> order = direction.equals("descending") ? ascending.reversed() : ascending;
        purchases().waitForRows(rows -> rows.size() >= 3 && isSorted(rows, order));
    }

    private static boolean isSorted(List<MyPurchasesPage.Row> rows, Comparator<MyPurchasesPage.Row> order) {
        for (int i = 1; i < rows.size(); i++) {
            if (order.compare(rows.get(i - 1), rows.get(i)) > 0) {
                return false;
            }
        }
        return true;
    }

    private static BigDecimal number(String text) {
        return new BigDecimal(text.replace(",", ""));
    }

    @Then("the purchases should have no edit or cancel action")
    public void noActions() {
        assertEquals(0, purchases().actionCount());
    }

    @When("I click the plant name {string} in My Purchases")
    public void clickPlantName(String key) {
        purchases().clickPlant(plants.plantName(key));
    }

    // ---------- Client without purchases ----------

    @When("I log out and log in to the Client App as Client {string}")
    public void logInAs(String clientKey) {
        new ClientHeader(driver()).clickLogout();
        purchases().waitForAlertMessage("You have been logged out successfully.");
        ClientLoginPage login = new ClientLoginPage(driver());
        login.open();
        login.login(purchasesApi.username(clientKey), M6PurchaseApiSteps.REGISTERED_PASSWORD);
        login.waitForUrlContains("/client/plants");
    }

    @Then("My Purchases should be empty with the message {string}")
    public void purchasesEmpty(String message) {
        purchases().openEmpty();
        assertEquals(message, purchases().emptyMessage());
    }

    @Then("the {string} button should open the Plant Catalog")
    public void browseButton(String text) {
        assertEquals(text, purchases().browseButtonText());
        purchases().clickBrowse();
        purchases().waitForUrlContains("/client/plants");
    }
}
