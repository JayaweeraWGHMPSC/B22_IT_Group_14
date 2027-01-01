@ui @m1
Feature: M1 Dashboard and User Management - UI Automation
  Automates the 15 UI test cases from TestCaseDocument_M1_224121B (Group 14), based on SRS v2.2.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.

  @TC_UI_Dashboard_01
  Scenario: Dashboard opens after login with four summary cards
    Given I am logged in to the Admin App
    Then I should be redirected to "/admin/dashboard"
    And the "Dashboard" menu item should be highlighted
    And the dashboard should show these cards:
      | Categories   | Main categories, Sub-categories |
      | Plants       | Total plants, Low stock         |
      | Sales        | Total sales, Total revenue      |
      | Client Users | Total, Active, Inactive         |

  @TC_UI_Dashboard_02
  Scenario: Dashboard counts match the Admin list pages
    Given a main category exists via API with key "dashMain"
    And a sub-category exists via API with key "dashSub" under "dashMain"
    And a plant "dashPlant" with price 12.50 and quantity 10 exists under "dashSub"
    And the Admin sells 1 of plant "dashPlant"
    And I am logged in to the Admin App
    When I open the Dashboard
    Then every dashboard count should match its list page

  @TC_UI_Dashboard_03 @known-bug @BUG_M3_004
  Scenario: Low stock count matches the Low badges for quantity 0, 4 and 5
    Given a main category exists via API with key "lowMain"
    And a sub-category exists via API with key "lowSub" under "lowMain"
    And I note the current dashboard summary
    And a plant "qty0" with price 5.00 and quantity 0 exists under "lowSub"
    And a plant "qty4" with price 5.00 and quantity 4 exists under "lowSub"
    And a plant "qty5" with price 5.00 and quantity 5 exists under "lowSub"
    And I am logged in to the Admin App
    When I open the Dashboard
    Then the Low stock card value should have increased by 2
    And plant "qty0" should have a Low badge in the plant list
    And plant "qty4" should have a Low badge in the plant list
    And plant "qty5" should not have a Low badge in the plant list

  @TC_UI_Dashboard_04
  Scenario: Sales total and revenue include Admin sales and Client purchases
    Given a main category exists via API with key "revMain"
    And a sub-category exists via API with key "revSub" under "revMain"
    And a plant "rose" with price 12.50 and quantity 50 exists under "revSub"
    And a plant "fern" with price 8.00 and quantity 50 exists under "revSub"
    And I note the current dashboard summary
    And the Admin sells 3 of plant "rose"
    And the default Client buys 2 of plant "fern"
    And I am logged in to the Admin App
    When I open the Dashboard
    Then the sales card should show 2 more sales and "53.50" more revenue with two decimals

  @TC_UI_Dashboard_05
  Scenario: User list shows the details, status badge and action for every Client
    Given a Client "active" is registered
    And a Client "inactive" is registered
    And Client "inactive" has been deactivated
    And I am logged in to the Admin App
    When I open the Users page
    Then the Users table should have the columns "Username, Full Name, Email, Registered Date, Status, Action"
    And the row for Client "active" should show a "green" "Active" badge and the action "Deactivate"
    And the row for Client "inactive" should show a "grey" "Inactive" badge and the action "Activate"
    And the Admin account should not be found on the Users page

  # The app cannot delete Clients, so this needs at least 11 Clients instead of exactly 11.
  @TC_UI_Dashboard_06
  Scenario: User list shows 10 Clients per page with the newest first
    Given at least 11 Clients exist
    And I am logged in to the Admin App
    When I open the Users page
    Then the Users table should show the 10 newest Clients
    And the Registered Date header should show a descending sort arrow
    And the summary line and page buttons should match the number of Clients
    When I click Next on the Users page
    Then the Users table should show the Clients on page 2

  @TC_UI_Dashboard_07
  Scenario: Admin can search users with the Search button or Enter
    Given a Client "john" is registered
    And I am logged in to the Admin App
    When I open the Users page
    Then the user search box placeholder should be "Username or email"
    When I search users for "USER" with the Search button
    Then the Users table should show the default Client
    When I search users for "EXAMPLE" with the Enter key
    Then the Users table should show Client "john"
    When I search users for "zzzz" with the Search button
    Then the Users table should show "No users found" and an empty summary line

  @TC_UI_Dashboard_08
  Scenario: Status filter is applied immediately
    Given a Client "active" is registered
    And a Client "inactive" is registered
    And Client "inactive" has been deactivated
    And I am logged in to the Admin App
    When I open the Users page
    Then the selected status filter should be "All"
    When I choose the status filter "Active"
    Then the Users table should show only "Active" Clients
    And the Users table should show Client "active"
    When I choose the status filter "Inactive"
    Then the Users table should show only "Inactive" Clients
    And the Users table should show Client "inactive"
    When I choose the status filter "All"
    Then the Users table should show Client "active"
    And the Users table should show Client "inactive"

  @TC_UI_Dashboard_09 @known-bug @BUG_M1_002
  Scenario: Cancelling the Deactivate dialog changes nothing
    Given a Client "john" is registered
    And I am logged in to the Admin App
    When I click Deactivate for Client "john"
    Then the Deactivate dialog should ask about Client "john"
    When I click "Cancel" in the Deactivate dialog
    Then Client "john" should stay Active with no message

  @TC_UI_Dashboard_10
  Scenario: Admin can deactivate a Client after confirming
    Given a Client "john" is registered
    And I am logged in to the Admin App
    When I click Deactivate for Client "john"
    And I click "Deactivate" in the Deactivate dialog
    Then the alert message "User deactivated successfully." should be displayed
    And the row for Client "john" should show a "grey" "Inactive" badge and the action "Activate"

  @TC_UI_Dashboard_11
  Scenario: Admin can activate a Client without a confirmation dialog
    Given a Client "john" is registered
    And Client "john" has been deactivated
    And I am logged in to the Admin App
    When I click Activate for Client "john"
    Then no confirmation dialog should be displayed
    And the alert message "User activated successfully." should be displayed
    And the row for Client "john" should show a "green" "Active" badge and the action "Deactivate"

  @TC_UI_Dashboard_12
  Scenario: Admin can only activate or deactivate users
    Given a Client "active" is registered
    And a Client "inactive" is registered
    And Client "inactive" has been deactivated
    And I am logged in to the Admin App
    When I open the Users page
    Then the only actions in the Users table should be Activate and Deactivate

  # Uses the default Client, because new Clients cannot log in (BUG_M5_001).
  @TC_UI_Dashboard_13
  Scenario: A logged-in Client is logged out after being deactivated
    Given I am logged in to the Client App
    When the Admin deactivates the default Client from the Users page in another tab
    And the Client opens My Purchases
    Then I should be redirected to "/client/login"
    And the alert message "Your account is inactive. Please contact support." should be displayed

  # The top bar typo is BUG_M1_004 in the Group 14 final report.
  @TC_UI_Dashboard_14 @known-bug @BUG_M1_004
  Scenario: Admin layout shows the top bar, navigation panel and tab title
    Given I am logged in to the Admin App
    When I navigate directly to "/admin"
    Then I should be redirected to "/admin/dashboard"
    And the browser tab title should be "Dashboard | QA Training App Admin"
    And the navigation panel should list "Dashboard, Categories, Plants, Sales, Users" with icons
    And the "Dashboard" menu item should be highlighted
    And the top bar should show the logo, the username "admin" and a Logout button
    And the Admin top bar branding text should be "QA Training App · Admin"

  @TC_UI_Dashboard_15 @known-bug @BUG_M1_001
  Scenario: Each dashboard card link opens its list page
    Given I am logged in to the Admin App
    Then each dashboard link should open its page with the matching menu item highlighted:
      | View categories | /admin/categories | Categories |
      | View plants     | /admin/plants     | Plants     |
      | View sales      | /admin/sales      | Sales      |
      | View users      | /admin/users      | Users      |
