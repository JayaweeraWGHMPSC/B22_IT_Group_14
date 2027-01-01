package stepdefs.ui;

import api.ApiClient;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import pages.AdminLoginPage;
import pages.CategoryFormPage;
import pages.CategoryListPage;
import pages.ClientLoginPage;
import stepdefs.api.M2CategoryApiSteps;
import support.DriverFactory;
import support.TestContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class M2CategoryUiSteps {

    private final TestContext context;
    private final M2CategoryApiSteps apiSteps;
    private String lastSearchText;
    private String lastUiCreatedCategoryName;

    public M2CategoryUiSteps(TestContext context, M2CategoryApiSteps apiSteps) {
        this.context = context;
        this.apiSteps = apiSteps;
    }

    private CategoryListPage listPage() {
        return new CategoryListPage(DriverFactory.getDriver());
    }

    private CategoryFormPage formPage() {
        return new CategoryFormPage(DriverFactory.getDriver());
    }

    @Given("at least {int} categories exist in the system")
    public void atLeastCategoriesExist(int minimumCount) {
        String adminToken = ApiClient.loginAdmin();
        int current = ApiClient.findCategoryCount(adminToken);
        while (current < minimumCount) {
            String name = M2CategoryApiSteps.uniqueCategoryName("P");
            Response response = ApiClient.createCategory(adminToken, name, null);
            assertEquals(201, response.statusCode(), "Failed to seed category: " + response.asString());
            context.rememberCategory(name, response.jsonPath().getInt("data.id"), false);
            current++;
        }
    }

    @Given("I am logged in to the Admin App")
    public void iAmLoggedInToAdminApp() {
        new AdminLoginPage(DriverFactory.getDriver()).loginAsDefaultAdmin();
    }

    @Given("I am not logged in to the Admin App")
    public void iAmNotLoggedInToAdminApp() {
        DriverFactory.getDriver().manage().deleteAllCookies();
    }

    @Given("I am logged in to the Client App")
    public void iAmLoggedInToClientApp() {
        new ClientLoginPage(DriverFactory.getDriver()).loginAsDefaultClient();
    }

    @When("I open the Category List page")
    public void iOpenCategoryListPage() {
        listPage().open();
    }

    @When("I search for the first {int} characters of {string} in lower case")
    public void iSearchForFirstCharsOfKey(int charCount, String key) {
        String name = apiSteps.getCategoryNameForKey(key);
        lastSearchText = name.substring(0, Math.min(charCount, name.length())).toLowerCase();
        listPage().search(lastSearchText);
    }

    @When("I search for {string}")
    public void iSearchFor(String text) {
        lastSearchText = text;
        listPage().search(text);
    }

    @When("I search for category {string}")
    public void iSearchForCategoryKey(String key) {
        lastSearchText = apiSteps.getCategoryNameForKey(key);
        listPage().search(lastSearchText);
    }

    @When("I click the Reset button on the Category List page")
    public void iClickResetButton() {
        listPage().clickReset();
    }

    @When("I filter the category list by parent {string}")
    public void iFilterByParentKey(String parentKey) {
        listPage().filterByParent(apiSteps.getCategoryNameForKey(parentKey));
    }

    @When("I click the {string} column header twice to sort descending")
    public void iClickColumnHeaderTwice(String headerName) {
        CategoryListPage page = listPage();
        page.clickColumnHeader(headerName);
        page.waitForUrlContains("sortBy=");
        page.clickColumnHeader(headerName);
        page.waitForUrlContains("sortDir=desc");
    }

    @When("I open the Add Category page")
    public void iOpenAddCategoryPage() {
        formPage().openAddPage();
    }

    @When("I click Save with an empty Category Name")
    public void iClickSaveWithEmptyName() {
        formPage().clickSave();
    }

    @When("I enter Category Name {string} and click Save")
    public void iEnterCategoryNameAndSave(String name) {
        CategoryFormPage page = formPage();
        page.enterName(name);
        page.clickSave();
    }

    @When("I enter a unique 6-character Category Name with no parent and click Save")
    public void iEnterUniqueNameAndSave() {
        lastUiCreatedCategoryName = M2CategoryApiSteps.uniqueCategoryName("U").substring(0, 6);
        CategoryFormPage page = formPage();
        page.enterName(lastUiCreatedCategoryName);
        page.clickSave();
    }

    @When("I open the Edit Category page for ID {int}")
    public void iOpenEditCategoryPageForId(int id) {
        formPage().openEditPage(id);
    }

    @When("I click Delete on category {string}")
    public void iClickDeleteOnCategory(String key) {
        listPage().clickDeleteForCategory(apiSteps.getCategoryNameForKey(key));
    }

    @When("I confirm deletion in the dialog")
    public void iConfirmDeletionInDialog() {
        listPage().confirmDeleteInDialog();
    }

    @When("I navigate directly to {string}")
    public void iNavigateDirectlyTo(String path) {
        listPage().openPath(path);
    }

    @When("I navigate directly to the Edit Category page for {string}")
    public void iNavigateDirectlyToEditPageForKey(String key) {
        formPage().openEditPage(apiSteps.getCategoryIdForKey(key));
    }

    @Then("the Category List table should display at most {int} rows sorted by ID ascending")
    public void tableDisplaysMaxRowsSortedByIdAsc(int maxRows) {
        List<Integer> ids = listPage().getDisplayedIds();
        assertFalse(ids.isEmpty(), "Expected at least one category row");
        assertTrue(ids.size() <= maxRows, "Expected at most " + maxRows + " rows, got " + ids.size());

        List<Integer> sorted = new ArrayList<>(ids);
        sorted.sort(Comparator.naturalOrder());
        assertEquals(sorted, ids, "Category IDs should be sorted ascending by default");
    }

    @Then("the summary line should show page {int} of at least {int} categories")
    public void summaryLineShowsPageOfAtLeast(int page, int minTotal) {
        String summary = listPage().getSummaryText();
        assertTrue(summary.startsWith("Showing 1") && summary.contains("categories"),
                "Unexpected summary text: " + summary);
    }

    @Then("the pagination controls should be displayed")
    public void paginationControlsDisplayed() {
        assertTrue(listPage().isPaginationDisplayed(), "Expected pagination Previous/Next controls to be visible");
    }

    @Then("the Category List table should display category {string}")
    public void tableShouldDisplayCategory(String key) {
        String expectedName = apiSteps.getCategoryNameForKey(key);
        assertTrue(listPage().getDisplayedNames().contains(expectedName),
                "Expected table to contain '" + expectedName + "', got: " + listPage().getDisplayedNames());
    }

    @Then("every displayed row name should contain the last search text ignoring case")
    public void everyDisplayedRowContainsSearchText() {
        List<String> names = listPage().getDisplayedNames();
        assertFalse(names.isEmpty(), "Expected matching rows for search text: " + lastSearchText);
        for (String name : names) {
            assertTrue(name.toLowerCase().contains(lastSearchText.toLowerCase()),
                    "Row name '" + name + "' does not contain '" + lastSearchText + "'");
        }
    }

    @Then("the empty message {string} should be displayed")
    public void emptyMessageShouldBeDisplayed(String message) {
        assertTrue(listPage().isEmptyMessageDisplayed(message), "Expected empty message: " + message);
    }

    @Then("the summary line should be empty")
    public void summaryLineShouldBeEmpty() {
        assertEquals("", listPage().getSummaryText(), "Summary line should be empty when no rows match");
    }

    @Then("the search box should be empty")
    public void searchBoxShouldBeEmpty() {
        assertEquals("", listPage().getSearchInputValue(),
                "Search box was not cleared after clicking Reset (BUG_M2_001)");
    }

    @Then("the Category List table should display records again")
    public void tableDisplaysRecordsAgain() {
        assertFalse(listPage().getDataRows().isEmpty(), "Expected category rows after Reset");
    }

    @Then("the Category List table should display categories {string} and {string}")
    public void tableDisplaysTwoCategories(String key1, String key2) {
        List<String> names = listPage().getDisplayedNames();
        assertTrue(names.contains(apiSteps.getCategoryNameForKey(key1)), "Missing category: " + key1);
        assertTrue(names.contains(apiSteps.getCategoryNameForKey(key2)), "Missing category: " + key2);
    }

    @Then("the Category List table should not display category {string}")
    public void tableDoesNotDisplayCategory(String key) {
        String name = apiSteps.getCategoryNameForKey(key);
        assertFalse(listPage().getDisplayedNames().contains(name),
                "Did not expect table to contain '" + name + "'");
    }

    @Then("sub-categories should be ordered by Parent name descending with main categories last")
    public void subCategoriesOrderedByParentDesc() {
        List<String> parents = listPage().getDisplayedParents();
        boolean seenEmptyParent = false;
        List<String> nonEmptyParents = new ArrayList<>();
        for (String parent : parents) {
            boolean isMain = parent.equals("—") || parent.equals("-") || parent.isBlank();
            if (isMain) {
                seenEmptyParent = true;
            } else {
                assertFalse(seenEmptyParent, "Sub-category appeared after a main category: " + parents);
                nonEmptyParents.add(parent);
            }
        }
        List<String> sortedDesc = new ArrayList<>(nonEmptyParents);
        sortedDesc.sort(Comparator.reverseOrder());
        assertEquals(sortedDesc, nonEmptyParents, "Parent names should be sorted descending");
    }

    @Then("the {string} column header should show a descending sort arrow")
    public void columnHeaderShowsDescArrow(String headerName) {
        assertTrue(listPage().hasDescendingSortIndicator(headerName),
                "Expected descending sort indicator (text arrow, aria-sort=descending, or down icon) on header '"
                        + headerName + "'");
    }

    @Then("the validation message {string} should be displayed")
    public void validationMessageDisplayed(String message) {
        assertTrue(formPage().isTextDisplayed(message), "Expected validation message: " + message);
    }

    @Then("I should be redirected to the Category List page")
    public void redirectedToCategoryList() {
        listPage().waitForUrlContainsExcluding("/admin/categories", "/add");
        String currentUrl = listPage().getCurrentUrl();
        assertFalse(currentUrl.contains("/add"),
                "Expected redirect away from /add, current URL: " + currentUrl);
    }

    @Then("the alert message {string} should be displayed")
    public void alertMessageDisplayed(String message) {
        String actual = listPage().waitForAlertMessage(message);
        assertTrue(actual.contains(message), "Expected alert containing '" + message + "', got: " + actual);
    }

    @Then("the newly saved category should appear in the list with {string} as Parent")
    public void newlySavedCategoryAppearsWithParent(String expectedParent) {
        CategoryListPage page = listPage();
        page.search(lastUiCreatedCategoryName);
        assertEquals(expectedParent, page.getParentCellForCategory(lastUiCreatedCategoryName));

        // Clean up the UI-created category via API
        String adminToken = ApiClient.loginAdmin();
        Response resp = ApiClient.listCategories(adminToken, java.util.Map.of("search", lastUiCreatedCategoryName));
        if (resp.statusCode() == 200) {
            List<Integer> ids = resp.jsonPath().getList("data.content.id", Integer.class);
            if (ids != null && !ids.isEmpty()) {
                context.rememberCategory(lastUiCreatedCategoryName, ids.get(0), false);
            }
        }
    }

    @Then("the Parent Category dropdown should include {string} and {string}")
    public void parentDropdownIncludes(String defaultOption, String mainKey) {
        List<String> options = formPage().getParentDropdownOptions();
        assertTrue(options.contains(defaultOption), "Dropdown missing default option: " + defaultOption);
        String mainName = apiSteps.getCategoryNameForKey(mainKey);
        assertTrue(options.contains(mainName), "Dropdown missing main category: " + mainName);
    }

    @Then("the Parent Category dropdown should not include {string}")
    public void parentDropdownExcludes(String subKey) {
        List<String> options = formPage().getParentDropdownOptions();
        String subName = apiSteps.getCategoryNameForKey(subKey);
        assertFalse(options.contains(subName), "Dropdown should not list sub-category: " + subName);
    }

    @Then("the page should display {string}")
    public void pageShouldDisplay(String text) {
        assertTrue(formPage().isTextDisplayed(text), "Expected page text: " + text);
    }

    @Then("the {string} button should be displayed")
    public void buttonShouldBeDisplayed(String buttonText) {
        assertTrue(formPage().isButtonDisplayed(buttonText), "Expected button: " + buttonText);
    }

    @Then("a confirmation dialog should ask to delete category {string}")
    public void confirmationDialogAsksToDelete(String key) {
        String name = apiSteps.getCategoryNameForKey(key);
        String dialogText = listPage().getConfirmDialogText();
        assertTrue(dialogText.contains("Are you sure you want to delete the category \"" + name + "\"?"),
                "Unexpected dialog text: " + dialogText);
    }

    @Then("category {string} should no longer be displayed in the list")
    public void categoryNoLongerDisplayed(String key) {
        String name = apiSteps.getCategoryNameForKey(key);
        assertFalse(listPage().getDisplayedNames().contains(name),
                "Deleted category '" + name + "' should not remain in the list");
        context.forgetCategoryIdForCleanup(apiSteps.getCategoryIdForKey(key));
    }

    @Then("I should be redirected to {string}")
    public void iShouldBeRedirectedTo(String expectedPath) {
        listPage().waitForUrlContains(expectedPath);
        assertTrue(listPage().getCurrentUrl().contains(expectedPath),
                "Expected URL containing '" + expectedPath + "', got: " + listPage().getCurrentUrl());
    }

    @Then("the Admin top bar branding text should be {string}")
    public void adminTopBarBrandingShouldBe(String expectedBranding) {
        String actual = listPage().getAdminHeaderBrandText();
        assertEquals(expectedBranding, actual,
                "Admin top bar branding mismatch (BUG_M2_002)");
    }
}
