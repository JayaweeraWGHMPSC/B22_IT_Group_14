package stepdefs.ui;

import api.ApiClient;
import config.ConfigReader;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.path.json.JsonPath;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WindowType;
import org.openqa.selenium.support.ui.WebDriverWait;
import pages.AdminLoginPage;
import pages.DashboardPage;
import pages.UsersPage;
import stepdefs.api.M1DashboardApiSteps;
import stepdefs.api.M1DashboardApiSteps.TestClient;
import support.DriverFactory;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI steps for M1 (Dashboard and User Management). Login, redirect and alert steps are shared from M2. */
public class M1DashboardUiSteps {

    private final M1DashboardApiSteps apiSteps;

    public M1DashboardUiSteps(M1DashboardApiSteps apiSteps) {
        this.apiSteps = apiSteps;
    }

    private DashboardPage dashboard() {
        return new DashboardPage(DriverFactory.getDriver());
    }

    private UsersPage users() {
        return new UsersPage(DriverFactory.getDriver());
    }

    // ---------- Dashboard ----------

    @When("I open the Dashboard")
    public void iOpenTheDashboard() {
        dashboard().open();
    }

    @Then("the {string} menu item should be highlighted")
    public void menuItemIsHighlighted(String name) {
        assertEquals(name, dashboard().getHighlightedMenuItem());
    }

    @Then("the dashboard should show these cards:")
    public void dashboardShowsCards(DataTable table) {
        Map<String, String> cards = table.asMap();
        assertEquals(Set.copyOf(cards.keySet()), Set.copyOf(dashboard().getCardTitles()));
        cards.forEach((title, labels) ->
                assertEquals(labels, String.join(", ", dashboard().getCardLabels(title)), "Labels in card " + title));
    }

    @Then("every dashboard count should match its list page")
    public void everyCountMatchesItsListPage() {
        DashboardPage page = dashboard();
        int categories = page.getCount("main-categories") + page.getCount("sub-categories");
        int plants = page.getCount("total-plants");
        int sales = page.getCount("total-sales");
        int total = page.getCount("total-users");
        int active = page.getCount("active-users");
        int inactive = page.getCount("inactive-users");

        assertEquals(totalOnPage("/admin/categories"), categories, "Main + sub-categories");
        assertEquals(totalOnPage("/admin/plants"), plants, "Total plants");
        assertEquals(totalOnPage("/admin/sales"), sales, "Total sales");
        assertEquals(totalOnPage("/admin/users"), total, "Total users");
        assertEquals(totalOnPage("/admin/users?status=ACTIVE"), active, "Active users");
        assertEquals(totalOnPage("/admin/users?status=INACTIVE"), inactive, "Inactive users");
    }

    private int totalOnPage(String path) {
        users().openList(path);
        return users().getTotalFromSummary();
    }

    @Then("the Low stock card value should have increased by {int}")
    public void lowStockIncreased(int increase) {
        assertEquals(apiSteps.summaryBefore().getInt("data.plants.lowStock") + increase, dashboard().getCount("low-stock"));
    }

    @Then("plant {string} should have a Low badge in the plant list")
    public void plantHasLowBadge(String key) {
        assertTrue(hasLowBadge(key), "Expected a Low badge for " + key);
    }

    @Then("plant {string} should not have a Low badge in the plant list")
    public void plantHasNoLowBadge(String key) {
        assertFalse(hasLowBadge(key), "Quantity 5 is not below 5, so " + key + " should have no Low badge");
    }

    private boolean hasLowBadge(String key) {
        String name = apiSteps.plantName(key);
        users().openList("/admin/plants?search=" + name);
        return users().plantHasLowBadge(name);
    }

    @Then("the sales card should show {int} more sales and {string} more revenue with two decimals")
    public void salesCardIncreased(int sales, String revenue) {
        JsonPath before = apiSteps.summaryBefore();
        assertEquals(before.getInt("data.sales.total") + sales, dashboard().getCount("total-sales"), "Total sales");
        BigDecimal expected = new BigDecimal(before.getString("data.sales.revenue")).add(new BigDecimal(revenue));
        assertEquals(String.format(Locale.US, "%,.2f", expected), dashboard().getStatText("total-revenue"), "Total revenue");
    }

    @Then("each dashboard link should open its page with the matching menu item highlighted:")
    public void eachLinkOpensItsPage(DataTable table) {
        List<String> wrongLinks = new ArrayList<>(); // collect all problems, so one wrong link does not hide another
        for (List<String> row : table.asLists()) {
            dashboard().open();
            dashboard().clickCardLink(row.get(0));
            String url = dashboard().getCurrentUrl();
            String menu = dashboard().getHighlightedMenuItem();
            if (!url.endsWith(row.get(1)) || !menu.equals(row.get(2))) {
                wrongLinks.add(row.get(0) + " opened " + url + " (menu: " + menu + ")");
            }
        }
        assertTrue(wrongLinks.isEmpty(), "Wrong links: " + wrongLinks);
    }

    @Then("the browser tab title should be {string}")
    public void tabTitleIs(String title) {
        assertEquals(title, dashboard().getTabTitle());
    }

    @Then("the navigation panel should list {string} with icons")
    public void navigationPanelLists(String items) {
        assertEquals(items, String.join(", ", dashboard().getMenuItems()));
        assertTrue(dashboard().everyMenuItemHasAnIcon(), "A menu item has no icon");
    }

    @Then("the top bar should show the logo, the username {string} and a Logout button")
    public void topBarShows(String username) {
        assertTrue(dashboard().isLogoDisplayed(), "Logo is not displayed");
        assertEquals(username, dashboard().getLoggedInUsername());
        assertEquals("Logout", dashboard().getLogoutText());
    }

    // ---------- Users list ----------

    @When("I open the Users page")
    public void iOpenTheUsersPage() {
        users().open();
    }

    @Then("the Users table should have the columns {string}")
    public void usersTableHasColumns(String columns) {
        assertEquals(columns, String.join(", ", users().getColumnHeaders()));
    }

    @Then("the row for Client {string} should show a {string} {string} badge and the action {string}")
    public void rowShows(String key, String colour, String status, String action) {
        TestClient client = apiSteps.client(key);
        String username = client.username();
        UsersPage page = users();
        page.waitForStatus(username, status);
        assertEquals(client.fullName(), page.getCell(username, "user-fullname"));
        assertEquals(client.email(), page.getCell(username, "user-email"));
        assertEquals(sriLankaDate(client.registeredAt()), page.getCell(username, "user-registered"));
        assertEquals(colour, page.getBadgeColour(username), "Badge colour");
        assertEquals(action, page.getAction(username), "Action");
    }

    /** SRS 2.5 and 6.6.1: dates are shown in Sri Lanka time, for example "26 Nov 2026". */
    private static String sriLankaDate(String utcTime) {
        return DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
                .withZone(ZoneId.of("Asia/Colombo")).format(Instant.parse(utcTime));
    }

    @Then("the Admin account should not be found on the Users page")
    public void adminIsNotListed() {
        users().openForUser(ConfigReader.adminUsername());
        assertFalse(users().getUsernames().contains(ConfigReader.adminUsername()), "Admin account is listed");
    }

    private static List<String> usernamesFromApi(int page) {
        return ApiClient.listUsers(ApiClient.loginAdmin(), Map.of("page", page, "size", 10))
                .jsonPath().getList("data.content.username");
    }

    @Then("the Users table should show the {int} newest Clients")
    public void showsNewestClients(int count) {
        assertEquals(count, users().getRowCount());
        // The API order (newest registration first) is checked in TC_API_Dashboard_06.
        assertEquals(usernamesFromApi(1), users().getUsernames());
    }

    @Then("the Registered Date header should show a descending sort arrow")
    public void dateHeaderIsDescending() {
        assertEquals("descending", users().getDateSortDirection());
    }

    @Then("the summary line and page buttons should match the number of Clients")
    public void summaryAndPageButtonsMatch() {
        int total = M1DashboardApiSteps.totalOf("users", Map.of());
        assertEquals("Showing 1–10 of " + total + " users", users().getSummary());
        assertTrue(users().getPageButtons().containsAll(List.of("Previous", "1", "2", "Next")),
                "Page buttons: " + users().getPageButtons());
    }

    @When("I click Next on the Users page")
    public void iClickNext() {
        users().clickNext();
    }

    @Then("the Users table should show the Clients on page 2")
    public void showsPageTwo() {
        int total = M1DashboardApiSteps.totalOf("users", Map.of());
        int last = Math.min(20, total);
        String range = last == 11 ? "11" : "11–" + last;
        assertEquals(usernamesFromApi(2), users().getUsernames());
        assertEquals("Showing " + range + " of " + total + " users", users().getSummary());
    }

    // ---------- Search and filter ----------

    @Then("the user search box placeholder should be {string}")
    public void searchPlaceholderIs(String placeholder) {
        assertEquals(placeholder, users().getSearchPlaceholder());
    }

    @When("I search users for {string} with the Search button")
    public void iSearchWithButton(String text) {
        users().searchWithButton(text);
    }

    @When("I search users for {string} with the Enter key")
    public void iSearchWithEnter(String text) {
        users().searchWithEnter(text);
    }

    @Then("the Users table should show the default Client")
    public void showsDefaultClient() {
        assertTrue(users().getUsernames().contains(ConfigReader.clientUsername()), "Shown: " + users().getUsernames());
    }

    @Then("the Users table should show Client {string}")
    public void showsClient(String key) {
        assertTrue(users().getUsernames().contains(apiSteps.client(key).username()), "Shown: " + users().getUsernames());
    }

    @Then("the Users table should show {string} and an empty summary line")
    public void showsEmptyMessage(String message) {
        assertEquals(message, users().getTableText());
        assertEquals("", users().getSummary());
    }

    @Then("the selected status filter should be {string}")
    public void selectedFilterIs(String status) {
        assertEquals(status, users().getSelectedStatusFilter());
    }

    @When("I choose the status filter {string}")
    public void iChooseStatusFilter(String status) {
        users().chooseStatusFilter(status);
    }

    @Then("the Users table should show only {string} Clients")
    public void showsOnlyStatus(String status) {
        assertEquals(Set.of(status), Set.copyOf(users().getColumn("user-status")));
    }

    // ---------- Activate and deactivate ----------

    @When("I click Deactivate for Client {string}")
    public void iClickDeactivate(String key) {
        String username = apiSteps.client(key).username();
        users().openForUser(username);
        users().clickDeactivate(username);
    }

    @When("I click Activate for Client {string}")
    public void iClickActivate(String key) {
        String username = apiSteps.client(key).username();
        users().openForUser(username);
        users().clickActivate(username);
    }

    @Then("the Deactivate dialog should ask about Client {string}")
    public void dialogAsksAbout(String key) {
        assertEquals("Deactivate user", users().getDialogTitle());
        assertEquals("Are you sure you want to deactivate " + apiSteps.client(key).username() + "?", users().getDialogMessage());
        assertEquals(List.of("Cancel", "Deactivate"), users().getDialogButtons());
    }

    @When("I click {string} in the Deactivate dialog")
    public void iClickInDialog(String button) {
        users().clickDialogButton(button);
    }

    @Then("no confirmation dialog should be displayed")
    public void noDialog() {
        assertFalse(users().isDialogDisplayed(), "Activate should not ask for confirmation");
    }

    @Then("Client {string} should stay Active with no message")
    public void clientStaysActive(String key) {
        TestClient client = apiSteps.client(key);
        assertFalse(becomesInactive(client), "The Client was deactivated although the Admin clicked Cancel");
        assertEquals("Active", users().getStatus(client.username()));
        assertFalse(users().hasAlert(), "No message should appear after Cancel");
    }

    /** Watches for 3 seconds, because a wrong deactivation would happen just after the dialog closes. */
    private boolean becomesInactive(TestClient client) {
        try {
            return new WebDriverWait(DriverFactory.getDriver(), Duration.ofSeconds(3))
                    .until(driver -> "INACTIVE".equals(apiSteps.statusOf(client)));
        } catch (TimeoutException stayedActive) {
            return false;
        }
    }

    @Then("the only actions in the Users table should be Activate and Deactivate")
    public void onlyActivateAndDeactivate() {
        List<String> controls = users().getAllRowControls();
        assertEquals(users().getRowCount(), controls.size(), "Each user should have exactly one action");
        assertEquals(Set.of("Activate", "Deactivate"), Set.copyOf(controls));
    }

    @When("the Admin deactivates the default Client from the Users page in another tab")
    public void adminDeactivatesDefaultClientInAnotherTab() {
        // The Admin App and Client App keep separate logins, so one browser can use both (SRS 3.4).
        String clientTab = DriverFactory.getDriver().getWindowHandle();
        DriverFactory.getDriver().switchTo().newWindow(WindowType.TAB);
        new AdminLoginPage(DriverFactory.getDriver()).loginAsDefaultAdmin();

        String username = ConfigReader.clientUsername();
        users().openForUser(username + "@"); // the "@" finds the email, so only the default Client matches
        apiSteps.markDefaultClientChanged();
        users().clickDeactivate(username);
        users().clickDialogButton("Deactivate");
        users().waitForStatus(username, "Inactive");
        DriverFactory.getDriver().switchTo().window(clientTab);
    }

    @When("the Client opens My Purchases")
    public void clientOpensMyPurchases() {
        users().openPath("/client/purchases");
    }
}
