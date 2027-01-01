package stepdefs.ui;

import io.cucumber.java.After;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.PlantFormPage;
import pages.PlantListPage;
import stepdefs.api.M2CategoryApiSteps;
import stepdefs.api.M3PlantApiSteps;
import support.DriverFactory;
import support.TestContext;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI steps for M3 (Plant Management). Login, alert, tab title, menu and dialog button steps are shared. */
public class M3PlantUiSteps {

    private final TestContext context;
    private final M2CategoryApiSteps categories;
    private final M3PlantApiSteps data;
    private final Set<String> typedNames = new HashSet<>();
    private String lastTypedName;

    public M3PlantUiSteps(TestContext context, M2CategoryApiSteps categories, M3PlantApiSteps data) {
        this.context = context;
        this.categories = categories;
        this.data = data;
    }

    private PlantListPage list() {
        return new PlantListPage(DriverFactory.getDriver());
    }

    private PlantFormPage form() {
        return new PlantFormPage(DriverFactory.getDriver());
    }

    /** Plants saved through the form have no known ID, so look them up for the normal clean-up (order 1, runs later). */
    @After(value = "@ui and @m3", order = 100)
    public void rememberPlantsSavedInTheForm() {
        for (String name : typedNames) {
            Integer id = M3PlantApiSteps.findPlantId(name);
            if (id != null) {
                context.rememberPlant(name, id);
            }
        }
    }

    /** For watching a test: -Dslow=3000 waits 3 seconds after each step, and 3 times longer after the failed step. */
    @AfterStep("@ui and @m3")
    public void pauseInSlowMode(Scenario scenario) throws InterruptedException {
        int pause = Integer.getInteger("slow", 0);
        if (pause > 0) {
            Thread.sleep(scenario.isFailed() ? pause * 3L : pause);
        }
    }

    // ---------- plant list ----------

    @When("I open the Plant List page")
    public void openList() {
        list().open();
    }

    @When("I filter the plant list by sub-category {string}")
    public void filterBySub(String subKey) {
        list().chooseCategory(categories.getCategoryNameForKey(subKey));
    }

    @When("I filter the plant list by All {string}")
    public void filterByMain(String mainKey) {
        list().chooseCategory("All " + categories.getCategoryNameForKey(mainKey));
    }

    @When("I search plants for {string}")
    public void search(String text) {
        list().search(text);
    }

    @When("I clear the plant search and press Enter")
    public void clearSearch() {
        list().clearSearchAndPressEnter();
    }

    @When("I click the {string} header of the plant list")
    public void clickHeader(String header) {
        list().clickHeader(header);
    }

    @Then("the plant columns should be {string}")
    public void columns(String expected) {
        assertEquals(List.of(expected.split(", ")), list().headers());
    }

    @Then("the plant list should show {string} in {string} under {string} with price {string} and quantity {string}")
    public void rowShows(String plantKey, String subKey, String mainKey, String price, String quantity) {
        PlantListPage.Row row = list().row(data.plantName(plantKey));
        assertEquals(categories.getCategoryNameForKey(subKey), row.category());
        assertEquals(categories.getCategoryNameForKey(mainKey), row.mainCategory());
        assertTrue(row.mainCategorySmallGrey(), "The main category should be small grey text");
        assertEquals(price, row.price());
        assertEquals(quantity, row.quantity());
    }

    @Then("{string} should have a yellow Low badge")
    public void hasLowBadge(String plantKey) {
        PlantListPage.Row row = list().row(data.plantName(plantKey));
        assertTrue(row.lowBadge() && row.yellowBadge(), "Expected a yellow Low badge: " + row);
    }

    @Then("{string} should have no Low badge")
    public void hasNoLowBadge(String plantKey) {
        assertFalse(list().row(data.plantName(plantKey)).lowBadge());
    }

    @Then("the Add Plant button and the Edit and Delete actions should be displayed")
    public void actionsDisplayed() {
        assertTrue(list().isAddPlantDisplayed());
        list().rows().forEach(row -> assertEquals("Edit, Delete", row.actions(), row.name()));
    }

    @Then("the plant list should show only {string}")
    public void showsOnly(String plantKeys) {
        List<String> expected = List.of(plantKeys.split(", ")).stream().map(data::plantName).sorted().toList();
        assertEquals(expected, list().names().stream().sorted().toList());
    }

    @Then("the displayed plants should be sorted by {word} {word}")
    public void sortedBy(String column, String direction) {
        List<PlantListPage.Row> rows = list().rows();
        Comparator<PlantListPage.Row> order = switch (column) {
            case "name" -> Comparator.comparing(PlantListPage.Row::name, String.CASE_INSENSITIVE_ORDER);
            case "price" -> Comparator.comparing(r -> number(r.price()));
            case "quantity" -> Comparator.comparing(r -> number(r.quantity()));
            default -> throw new IllegalArgumentException(column);
        };
        if (direction.equals("descending")) {
            order = order.reversed();
        }
        assertTrue(rows.size() > 1, "At least two plants are needed to check the sort");
        assertEquals(rows.stream().sorted(order).toList(), rows);
    }

    private static BigDecimal number(String text) {
        return new BigDecimal(text.replace(",", ""));
    }

    @Then("the {string} header should show an arrow pointing {word}")
    public void arrow(String header, String direction) {
        assertEquals(direction, list().sortArrow(header));
    }

    @Then("the {string} header of the plant list should not be clickable")
    public void notClickable(String header) {
        assertFalse(list().reactsToClick(header), header + " reacts to a click");
    }

    @Then("the plant list should say {string} with an empty summary line")
    public void emptyList(String message) {
        assertEquals(message, list().tableText());
        assertEquals("", list().summary());
    }

    @Then("the category filter should start with {string}")
    public void filterStartsWith(String text) {
        assertEquals(text, list().firstCategoryOption());
    }

    @Then("the category filter should group {string} under {string} after the All option")
    public void filterGroup(String subKeys, String mainKey) {
        String main = categories.getCategoryNameForKey(mainKey);
        List<String> options = list().categoryGroup(main);
        assertFalse(options.isEmpty(), "No group for " + main);
        assertEquals("All " + main, options.get(0));
        assertEquals(categoryNames(subKeys), options.stream().skip(1).sorted().toList());
    }

    private List<String> categoryNames(String keys) {
        return List.of(keys.split(", ")).stream().map(categories::getCategoryNameForKey).sorted().toList();
    }

    // ---------- list state in the address ----------

    @When("I search for the plants of {string}")
    public void searchForGroup(String subKey) {
        String name = data.plantGroup(subKey).get(0);
        list().search(name.substring(0, name.length() - 2));
    }

    @When("I go to page {int} of the plant list")
    public void goToPage(int page) {
        list().goToPage(page);
    }

    @When("I refresh the plant list")
    public void refresh() {
        list().refresh();
    }

    @When("I click Edit on the first plant and go back in the browser")
    public void editAndGoBack() {
        list().clickEdit(list().names().get(0));
        form().waitUntilLoaded();
        list().goBack();
    }

    @When("I change {word} to {string} in the address")
    public void changeAddress(String parameter, String value) {
        list().openWithParameter(parameter, value);
    }

    @Then("page {int} of the plants of {string} sorted by {word} should be shown")
    public void pageShown(int page, String subKey, String column) {
        List<String> names = data.plantGroup(subKey);  // cheapest first
        if (column.equals("name")) {
            names = names.stream().sorted().toList();
        }
        assertEquals(String.valueOf(page), list().currentPage());
        // Only the order is checked here. TC_API_Plant_12 checks the plant missing from page 2 (BUG_M3_002).
        List<String> shown = list().names();
        List<String> expected = names.subList((page - 1) * 10, Math.min(page * 10, names.size()));
        assertFalse(shown.isEmpty(), "No plants on page " + page);
        assertEquals(expected.stream().filter(shown::contains).toList(), shown);
        assertEquals("up", list().sortArrow(column.equals("name") ? "Name" : "Price"));
    }

    @Then("the search and the category filter {string} should be kept")
    public void filtersKept(String subKey) {
        assertTrue(data.plantGroup(subKey).get(0).startsWith(list().searchText()) && !list().searchText().isEmpty(),
                "Search box: " + list().searchText());
        assertEquals(categories.getCategoryNameForKey(subKey), list().selectedCategory());
    }

    // ---------- add and edit form ----------

    @When("I open the Add Plant page")
    public void openAdd() {
        form().openAdd();
    }

    @When("I fill the plant form with name {string}, category {string}, price {string} and quantity {string}")
    public void fillForm(String baseName, String subKey, String price, String quantity) {
        enterName(M3PlantApiSteps.uniqueName(baseName));
        form().selectCategory(categories.getCategoryNameForKey(subKey));
        form().enter("Price", price);
        form().enter("Quantity", quantity);
    }

    private void enterName(String name) {
        lastTypedName = name;
        typedNames.add(name);
        form().enter("Name", name);
    }

    @When("I enter a plant name of {int} characters")
    public void enterNameOfLength(int length) {
        enterName(M3PlantApiSteps.randomName(length));
    }

    @When("I enter the upper case name of {string}")
    public void enterUpperCaseName(String plantKey) {
        enterName(data.plantName(plantKey).toUpperCase());
    }

    @When("I enter plant {word} {string}")
    public void enterField(String field, String value) {
        form().enter(field, value);
    }

    @When("I save the plant form")
    public void save() {
        form().clickSave();
    }

    @When("I cancel the plant form")
    public void cancel() {
        form().clickCancel();
    }

    @Then("the whole plant name should be in the field")
    public void wholeNameTyped() {
        assertEquals(lastTypedName, form().value("Name"));
    }

    @Then("the plant {word} should show the red message {string}")
    public void fieldError(String field, String message) {
        assertTrue(form().showsRedErrorBelow(field, message), "The message should be red and below " + field);
    }

    @Then("the plant {word} field should contain {string}")
    public void fieldContains(String field, String value) {
        form().waitUntilLoaded();
        assertEquals(value, form().value(field));
    }

    @Then("I should be back on the plant list with the message {string}")
    public void backOnListWithMessage(String message) {
        new PlantListPage(DriverFactory.getDriver()).waitForAlertMessage(message);
        list().waitUntilLoaded();
        assertEquals("/admin/plants", path());
    }

    private static String path() {
        return java.net.URI.create(DriverFactory.getDriver().getCurrentUrl()).getPath();
    }

    @Then("the saved plant should be listed with price {string} and quantity {string}")
    public void savedPlantListed(String price, String quantity) {
        list().search(lastTypedName);
        PlantListPage.Row row = list().row(lastTypedName);
        assertEquals(price, row.price());
        assertEquals(quantity, row.quantity());
    }

    @Then("the plant category dropdown should start with {string}")
    public void dropdownStartsWith(String text) {
        assertEquals(text, form().categoryOptions().get(0));
    }

    @Then("the plant category dropdown should list {string} under {string}")
    public void dropdownGroup(String subKeys, String mainKey) {
        assertEquals(categoryNames(subKeys),
                form().categoryGroup(categories.getCategoryNameForKey(mainKey)).stream().sorted().toList());
    }

    @Then("the plant category dropdown should not offer main category {string}")
    public void dropdownWithoutMain(String mainKey) {
        String main = categories.getCategoryNameForKey(mainKey);
        assertFalse(form().categoryOptions().contains(main), main + " can be selected");
    }

    @When("I click Edit on plant {string}")
    public void clickEdit(String plantKey) {
        list().search(data.plantName(plantKey));
        list().clickEdit(data.plantName(plantKey));
        form().waitUntilLoaded();
    }

    @When("I open the Edit Plant page for ID {int}")
    public void openEdit(int id) {
        form().openEdit(id);
    }

    @Then("the plant form should not be displayed")
    public void formNotDisplayed() {
        assertFalse(form().isFormDisplayed());
    }

    @When("I click Back to Plants")
    public void backToPlants() {
        form().clickBackToPlants();
    }

    @Then("the Plant List page should be open")
    public void listIsOpen() {
        list().waitForUrlContainsExcluding("/admin/plants", "/admin/plants/");
        list().waitUntilLoaded();
        assertEquals("/admin/plants", path());
    }

    @Then("the typed plant should not be saved")
    public void typedPlantNotSaved() {
        assertNull(M3PlantApiSteps.findPlantId(lastTypedName), lastTypedName + " was saved");
    }

    // ---------- delete and log out ----------

    @When("I click Delete on plant {string}")
    public void clickDelete(String plantKey) {
        list().clickDelete(data.plantName(plantKey));
    }

    @Then("the dialog should ask to delete plant {string} with the buttons {string}")
    public void dialogAsks(String plantKey, String buttons) {
        assertEquals("Are you sure you want to delete the plant \"" + data.plantName(plantKey) + "\"?",
                list().dialogMessage());
        assertEquals(List.of(buttons.split(", ")), list().dialogButtons());
    }

    @Then("plant {string} should be listed")
    public void listed(String plantKey) {
        list().waitUntilLoaded();
        list().row(data.plantName(plantKey));
    }

    @Then("plant {string} should no longer be listed")
    public void notListed(String plantKey) {
        list().waitUntilNotListed(data.plantName(plantKey));
    }

    @When("I log out of the Admin App")
    public void logOut() {
        list().logOut();
    }
}
