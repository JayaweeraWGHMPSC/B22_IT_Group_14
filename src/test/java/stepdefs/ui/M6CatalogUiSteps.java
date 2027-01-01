package stepdefs.ui;

import config.ConfigReader;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import pages.CatalogPage;
import pages.ClientHeader;
import pages.ClientLoginPage;
import pages.PlantDetailsPage;
import stepdefs.api.M6CatalogApiSteps;
import support.DriverFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI steps for M6 Common Navigation, Plant Catalog and Plant Details. */
public class M6CatalogUiSteps {

    private static final String GREEN = "25, 135, 84";
    private static final Map<String, String> BADGE_COLORS = Map.of(
            "red", "220, 53, 69", "orange", "253, 126, 20", "green", GREEN);

    private final M6CatalogApiSteps data;

    public M6CatalogUiSteps(M6CatalogApiSteps data) {
        this.data = data;
    }

    private static WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private CatalogPage catalog() {
        return new CatalogPage(driver());
    }

    private PlantDetailsPage details() {
        return new PlantDetailsPage(driver());
    }

    private ClientHeader header() {
        return new ClientHeader(driver());
    }

    private static void assertColor(String rgb, String actual, String what) {
        // Chrome reports rgb(...) or rgba(..., 1)
        assertTrue(actual.contains(rgb), what + " colour is " + actual);
    }

    // ---------- header ----------

    @Then("the Client header should be green with the logo and {string}")
    public void headerIsGreen(String brand) {
        assertColor(GREEN, header().backgroundColor(), "Header");
        assertTrue(header().isLogoShown(), "Logo is not displayed");
        assertEquals(brand, header().brandText());
    }

    @Then("the Client header links should be {string}")
    public void headerLinks(String links) {
        assertEquals(List.of(links.split(", ")), header().links());
    }

    @Then("the highlighted Client header link should be {string}")
    public void highlightedLink(String link) {
        assertEquals(List.of(link), header().highlightedLinks());
    }

    @Then("the Client header should show the username {string}")
    public void headerUsername(String username) {
        assertEquals(username, header().username());
    }

    @Then("the Client header should appear on the details page of {string}, the login page and the registration page")
    public void headerOnGuestPages(String key) {
        for (String path : List.of("/client/plants/" + data.plantId(key), "/client/login", "/client/register")) {
            header().openPath(path);
            header().waitUntilShown();
        }
    }

    @Then("the Client header should appear on the Buy page of {string}")
    public void headerOnBuyPage(String key) {
        header().openPath("/client/plants/" + data.plantId(key) + "/buy");
        header().waitUntilShown();
    }

    @When("I click {string} in the Client header")
    public void clickInHeader(String text) {
        if (text.equals("QA Training App")) {
            header().clickBrand();
        } else {
            header().clickLink(text);
        }
    }

    // ---------- catalog ----------

    @When("I open the Plant Catalog")
    public void openCatalog() {
        catalog().open();
    }

    @When("I open the Plant Catalog for the main category")
    public void openCatalogForMainCategory() {
        catalog().open("?categoryId=" + data.mainCategoryId());
    }

    @Then("the catalog should show plants {int} to {int} in name order with the summary {string}")
    public void catalogShowsPlants(int from, int to, String summary) {
        catalog().waitForNames(data.createdNamesInOrder().subList(from - 1, to));
        catalog().waitForSummary(summary);
    }

    @Then("the summary line should be above the cards and the page buttons below them")
    public void summaryAndPagingPosition() {
        assertTrue(catalog().summaryIsAboveAndPagingBelowTheCards());
    }

    @Then("every card should show an icon, a name link, its category path, a price, a badge and a Buy button")
    public void everyCardIsComplete() {
        String path = data.categoryPath("Rose");
        for (CatalogPage.Card card : catalog().cards()) {
            assertTrue(card.hasIcon(), "No icon: " + card);
            assertTrue(card.link().matches("/client/plants/\\d+"), "Name is not a link: " + card);
            assertEquals(path, card.category());
            assertTrue(card.price().matches("[\\d,]+\\.\\d{2}"), "Price format: " + card);
            assertTrue(!card.badge().isEmpty(), "No badge: " + card);
        }
    }

    @Then("the card of {string} should show the price {string}")
    public void cardPrice(String key, String price) {
        assertEquals(price, catalog().card(data.plantName(key)).price());
    }

    @When("I go to page {int} of the catalog")
    public void goToCatalogPage(int page) {
        catalog().goToPage(page);
    }

    @Then("the cards should show these stock badges:")
    public void stockBadges(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            CatalogPage.Card card = catalog().card(data.plantName(row.get("plant")));
            assertEquals(row.get("badge"), card.badge());
            assertColor(BADGE_COLORS.get(row.get("color")), card.badgeColor(), row.get("plant") + " badge");
            assertEquals(row.get("buy").equals("enabled"), card.buyEnabled(), row.get("plant") + " Buy button");
        }
    }

    @When("I search the catalog for {string}")
    public void searchCatalog(String text) {
        catalog().search(text);
    }

    @When("I search the catalog for {string} and press Enter")
    public void searchCatalogWithEnter(String text) {
        catalog().searchWithEnter(text);
    }

    @Then("every card name should contain {string} and {string} should be listed")
    public void everyNameContains(String text, String key) {
        catalog().waitForCards(cards -> cards.stream().allMatch(c -> c.name().toLowerCase().contains(text))
                && cards.stream().anyMatch(c -> c.name().equals(data.plantName(key))));
    }

    @When("I reset the catalog filters")
    public void resetFilters() {
        catalog().reset();
        assertEquals("", catalog().searchText());
    }

    @Then("the Category dropdown should start with {string} and list the main category with its sub-categories")
    public void categoryDropdown(String first) {
        List<String> options = catalog().categoryOptions();
        assertEquals(first, options.get(0));
        int main = options.indexOf("All " + data.mainCategoryName());
        assertTrue(main > 0, "Main category is not listed: " + options);
        assertEquals(data.subCategoryNames(), options.subList(main + 1, main + 3).stream().sorted().toList());
    }

    @When("I choose all plants of the main category in the Category dropdown")
    public void chooseMainCategory() {
        catalog().selectCategory("All " + data.mainCategoryName());
    }

    @Then("the catalog should show {string} in this order")
    public void catalogShowsInOrder(String keys) {
        catalog().waitForNames(Stream.of(keys.split(", ")).map(data::plantName).toList());
    }

    @Then("the Sort by dropdown should offer {string}")
    public void sortOptions(String options) {
        assertEquals(List.of(options.split(", ")), catalog().sortOptions());
    }

    @Then("the selected sort should be {string}")
    public void selectedSort(String option) {
        assertEquals(option, catalog().selectedSort());
    }

    @When("I sort the catalog by {string}")
    public void sortCatalog(String option) {
        catalog().selectSort(option);
    }

    @Then("the catalog should say {string}")
    public void catalogSays(String message) {
        assertEquals(message, catalog().emptyMessage());
    }

    @When("I click Buy on the card of {string}")
    public void clickBuy(String key) {
        catalog().clickBuy(data.plantName(key));
    }

    // ---------- details ----------

    @When("I open the details of {string} from the catalog")
    public void openDetails(String key) {
        everyNameContains("ros", key); // wait for the search, so the catalog address holds it
        catalog().clickPlantName(data.plantName(key));
        details().waitUntilShown();
    }

    @Then("the details card should show {string} with its category path, price {string} and availability {string}")
    public void detailsShow(String key, String price, String availability) {
        assertTrue(details().isIconShown(), "Plant icon is not displayed");
        assertEquals(data.plantName(key), details().heading());
        assertEquals(data.categoryPath(key), details().category());
        assertEquals(price, details().fact("Price"));
        assertEquals(availability, details().fact("Availability"));
        assertTrue(details().isBuyEnabled(), "Buy is disabled");
    }

    @Then("the browser tab should be titled with the name of {string}")
    public void tabTitle(String key) {
        assertEquals(data.plantName(key) + " | QA Training App", details().tabTitle());
    }

    @When("I click Back to Catalog")
    public void backToCatalog() {
        details().clickBackToCatalog();
    }

    @Then("the Plant Catalog should still be searching for {string}")
    public void stillSearching(String text) {
        catalog().waitForUrlContains("/client/plants?search=" + text);
        everyNameContains(text, "Rose");
        assertEquals(text, catalog().searchText());
    }

    // ---------- login redirect ----------

    @When("I log in on the Client login page")
    public void logInOnLoginPage() {
        new ClientLoginPage(driver()).login(ConfigReader.clientUsername(), ConfigReader.clientPassword());
    }

    @Then("the Buy Plant page of {string} should open")
    public void buyPageOpens(String key) {
        catalog().waitForUrlContains("/client/plants/" + data.plantId(key) + "/buy");
    }
}
