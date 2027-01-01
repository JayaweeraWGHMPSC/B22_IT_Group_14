package stepdefs.ui;

import api.ApiClient;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import pages.SalesListPage;
import pages.SellPlantPage;
import stepdefs.api.M4SalesApiSteps;
import support.DriverFactory;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class M4SalesUiSteps {

    private final M4SalesApiSteps data;

    public M4SalesUiSteps(M4SalesApiSteps data) {
        this.data = data;
    }

    private SalesListPage sales() {
        return new SalesListPage(DriverFactory.getDriver());
    }

    private SellPlantPage sell() {
        return new SellPlantPage(DriverFactory.getDriver());
    }

    private WebDriverWait waitAWhile() {
        return new WebDriverWait(DriverFactory.getDriver(), Duration.ofSeconds(10));
    }

    // Runs before the shared cleanup in TestHooks (order 1), which deletes the remembered sales.
    @After(value = "@ui and @m4", order = 100)
    public void rememberSalesMadeOnThePage() {
        data.rememberSalesForCleanup();
    }

    // ---------- Sell Plant page ----------

    @When("I open the Sales page and click Sell Plant")
    public void openSalesAndClickSellPlant() {
        sales().open();
        DriverFactory.getDriver().findElement(By.cssSelector("[data-testid='sell-plant']")).click();
        sell().waitForPlants();
    }

    @When("I open the Sell Plant page")
    public void openSellPlant() {
        sell().open();
    }

    @When("I select plant {string}")
    public void selectPlant(String key) {
        sell().selectPlant(data.plantName(key));
    }

    @When("I enter quantity {string}")
    public void enterQuantity(String quantity) {
        sell().enterQuantity(quantity);
    }

    @When("I click Sell")
    public void clickSell() {
        sell().clickSell();
    }

    @Then("the total line should read {string}")
    public void totalLine(String summary) {
        sell().waitForSummary(summary);
    }

    @Then("the {word} field should show {string}")
    public void fieldShows(String field, String message) {
        sell().waitForError(field, message);
    }

    @Then("the dropdown should start with {string}")
    public void dropdownStartsWith(String text) {
        assertEquals(text, sell().plantOptions().get(0));
    }

    @Then("the dropdown should list {string} with stock {int}")
    public void dropdownLists(String key, int stock) {
        String option = data.plantName(key) + " (Stock: " + stock + ")";
        assertTrue(sell().plantOptions().contains(option), "Missing " + option);
    }

    @Then("the dropdown should not list {string}")
    public void dropdownDoesNotList(String key) {
        sell().waitUntilNotListed(data.plantName(key));
    }

    @Then("the dropdown should be sorted by plant name")
    public void dropdownSorted() {
        List<String> names = sell().plantOptions().stream().skip(1)
                .map(o -> o.substring(0, o.lastIndexOf(" (Stock"))).toList();
        // symbols and emoji come before letters, like in the app
        Comparator<String> byName = Comparator.comparing(n -> n.replaceAll("\\p{So}", " "), String.CASE_INSENSITIVE_ORDER);
        assertEquals(names.stream().sorted(byName).toList(), names);
    }

    // ---------- Sales list ----------

    @When("I open the Sales page")
    public void openSales() {
        sales().open();
    }

    @When("I open the Sales page for plant {string}")
    public void openSalesForPlant(String key) {
        sales().open("?search=" + data.plantName(key));
    }

    @When("I open the Sales page for plant {string} with dates {string} to {string} in the address")
    public void openSalesWithDates(String key, String from, String to) {
        sales().open("?search=" + data.plantName(key) + "&soldFrom=" + from + "&soldTo=" + to);
    }

    @Then("the newest sale should be {string}, quantity {int}, total {string}, customer {string}")
    public void newestSale(String key, int quantity, String total, String customer) {
        sales().open("?search=" + data.plantName(key));
        sales().waitForAllRows(r -> r.plant().equals(data.plantName(key)));
        SalesListPage.Row row = sales().rows().get(0);
        assertEquals(String.valueOf(quantity), row.quantity());
        assertEquals(total, row.total());
        assertEquals(customer, row.customer());
    }

    @Then("the sold date should read {string}")
    public void soldDate(String date) {
        sales().waitForAllRows(r -> r.date().equals(date));
    }

    @Then("the columns should be {string}")
    public void columns(String expected) {
        assertEquals(List.of(expected.split(", ")), sales().headers());
    }

    @Then("{int} rows should be shown with the summary {string}")
    public void rowsAndSummary(int rows, String summary) {
        sales().waitForRowCount(rows);
        sales().waitForText("list-summary", summary);
    }

    @Then("every row should show total {string} and a Sri Lanka date")
    public void everyRow(String total) {
        sales().waitForAllRows(r -> r.total().equals(total)
                && r.date().matches("\\d{2} \\w{3} \\d{4}, \\d{2}:\\d{2}"));
    }

    @Then("the newest row should have customer {string} and the others {string}")
    public void newestRowCustomer(String newest, String others) {
        List<SalesListPage.Row> rows = sales().rows();
        assertEquals(newest, rows.get(0).customer());
        assertTrue(rows.stream().skip(1).allMatch(r -> r.customer().equals(others)), "Rows: " + rows);
    }

    @Then("the last row should be dated {string}")
    public void lastRowDate(String date) {
        List<SalesListPage.Row> rows = sales().rows();
        assertEquals(date, rows.get(rows.size() - 1).date());
    }

    @When("I go to page {int}")
    public void goToPage(int page) {
        sales().goToPage(page);
    }

    @Then("the search box placeholder should be {string}")
    public void placeholder(String text) {
        assertEquals(text, sales().searchPlaceholder());
    }

    @When("I search sales for {string}")
    public void searchSales(String text) {
        sales().search(text);
    }

    @When("I search sales for {string} and press Enter")
    public void searchSalesEnter(String text) {
        sales().searchWithEnter(text);
    }

    @Then("every row should match {string}")
    public void everyRowMatches(String text) {
        String term = text.toLowerCase();
        sales().waitForAllRows(r -> r.plant().toLowerCase().contains(term)
                || r.customer().toLowerCase().contains(term));
    }

    @Then("the sales table should say {string}")
    public void tableSays(String text) {
        sales().waitForTableText(text);
    }

    @Then("the customer type should be {string}")
    public void customerTypeIs(String type) {
        assertEquals(type, sales().customerType());
    }

    @When("I choose customer type {string}")
    public void chooseCustomerType(String type) {
        sales().selectCustomerType(type);
    }

    @Then("every row should have customer {string}")
    public void everyRowCustomer(String customer) {
        sales().waitForAllRows(r -> r.customer().equals(customer));
    }

    @When("I filter sales from {string} to {string}")
    public void filterDates(String from, String to) {
        sales().setDate("sale-sold-from", from);
        sales().setDate("sale-sold-to", to);
        sales().clickSearch();
    }

    @Then("the rows should be dated {string}")
    public void rowsDated(String dates) {
        List<String> expected = List.of(dates.split(" and "));
        waitAWhile().until(d -> sales().rows().stream()
                .map(r -> r.date().substring(0, 11)).toList().equals(expected));
    }

    @Then("the Sold to field should show {string}")
    public void soldToError(String message) {
        // Gherkin strings can't hold the double quotes, so they are written as single quotes
        sales().waitForText("sale-sold-to-error", message.replace('\'', '"'));
    }

    // ---------- delete ----------

    @When("I click Delete on the sale of {string}")
    public void clickDelete(String key) {
        sales().clickDelete(data.plantName(key));
    }

    @Then("the dialog should ask to delete {int} of {string} sold to {word}")
    public void dialogAsks(int quantity, String key, String customer) {
        assertEquals("Are you sure you want to delete the sale of " + quantity + " × \"" + data.plantName(key)
                + "\" to " + customer + "? The quantity will be returned to stock.", sales().confirmMessage());
    }

    @When("I cancel the dialog")
    public void cancel() {
        sales().cancelDelete();
    }

    @When("I confirm the dialog")
    public void confirm() {
        sales().confirmDelete();
    }

    @Then("the sale of {string} should still be listed")
    public void stillListed(String key) {
        sales().waitForAllRows(r -> r.plant().equals(data.plantName(key)));
    }

    // ---------- Client App ----------

    @Then("My Purchases should not show {string}")
    public void purchasesDoNotShow(String key) {
        openPurchases();
        assertFalse(DriverFactory.getDriver().findElement(By.tagName("main")).getText()
                .contains(data.plantName(key)));
    }

    @Then("My Purchases should show {string} bought on {string}")
    public void purchaseDate(String key, String date) {
        openPurchases();
        By cell = By.xpath("//tr[td[normalize-space()='" + data.plantName(key) + "']]/td[contains(@class,'purchase-date')]");
        assertEquals(date, waitAWhile().until(ExpectedConditions.visibilityOfElementLocated(cell)).getText());
    }

    private void openPurchases() {
        DriverFactory.getDriver().get(config.ConfigReader.baseUrl() + "/client/purchases");
        waitAWhile().until(d -> (Boolean) ((JavascriptExecutor) d).executeScript(
                "return document.querySelector('#purchases-body')?.children.length > 0"));
    }

    @Given("another session sells {int} of {string}")
    public void anotherSessionSells(int quantity, String key) {
        assertEquals(201, ApiClient.sell(ApiClient.loginAdmin(),
                Map.of("plantId", data.plantId(key), "quantity", quantity)).statusCode());
    }
}
