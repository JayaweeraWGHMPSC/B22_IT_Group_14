@ui @m4
Feature: M4 Sales Management and Sell Plant - UI
  15 UI test cases from TestCaseDocument_M4_224052M (SRS v2.2),
  plus one extra check for BUG_M4_004.

  @TC_UI_Sales_01
  Scenario: Admin sells 3 and sees the success message
    Given plant "Rose" exists with price 12.50 and stock 10
    And I am logged in to the Admin App
    When I open the Sales page and click Sell Plant
    And I select plant "Rose"
    And I enter quantity "3"
    Then the total line should read "Unit price 12.50 × 3 = Total 37.50"
    When I click Sell
    Then the alert message "Sale completed successfully" should be displayed
    And the newest sale should be "Rose", quantity 3, total "37.50", customer "Admin"
    And plant "Rose" should have 7 in stock

  @TC_UI_Sales_02
  Scenario: Dropdown lists only plants in stock, sorted by name
    Given plant "Rose" exists with price 12.50 and stock 10
    And plant "Fern" exists with price 8.00 and stock 5
    And plant "Cactus" exists with price 15.00 and stock 0
    And I am logged in to the Admin App
    When I open the Sell Plant page
    Then the dropdown should start with "Select a plant"
    And the dropdown should list "Fern" with stock 5
    And the dropdown should list "Rose" with stock 10
    And the dropdown should not list "Cactus"
    And the dropdown should be sorted by plant name

  @TC_UI_Sales_03
  Scenario: Quantity above stock
    Given plant "Fern" exists with price 8.00 and stock 5
    And I am logged in to the Admin App
    When I open the Sell Plant page
    And I select plant "Fern"
    And I enter quantity "6"
    And I click Sell
    Then the Quantity field should show "Only 5 items available in stock"
    And I should be redirected to "/admin/sales/new"
    And plant "Fern" should have 5 in stock

  @TC_UI_Sales_04
  Scenario: Selling all the stock removes the plant from the dropdown
    Given plant "Fern" exists with price 8.00 and stock 5
    And plant "Rose" exists with price 12.50 and stock 10
    And I am logged in to the Admin App
    When I open the Sell Plant page
    And I select plant "Fern"
    And I enter quantity "5"
    And I click Sell
    Then the alert message "Sale completed successfully" should be displayed
    When I open the Sell Plant page
    Then the dropdown should not list "Fern"

  @TC_UI_Sales_05
  Scenario: Empty form
    Given plant "Rose" exists with price 12.50 and stock 10
    And I am logged in to the Admin App
    When I open the Sell Plant page
    And I click Sell
    Then the Plant field should show "Plant is required"
    And the Quantity field should show "Quantity is required"

  @TC_UI_Sales_06
  Scenario: Quantity 0
    Given plant "Rose" exists with price 12.50 and stock 10
    And I am logged in to the Admin App
    When I open the Sell Plant page
    And I select plant "Rose"
    And I enter quantity "0"
    And I click Sell
    Then the Quantity field should show "Quantity must be greater than 0"
    And plant "Rose" should have 10 in stock

  @TC_UI_Sales_07
  Scenario: Sold date is shown in Sri Lanka time
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And that sale happened at "2026-11-25 19:00:00" UTC
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    Then the sold date should read "26 Nov 2026, 00:30"

  @TC_UI_Sales_08
  Scenario: Last stock is sold elsewhere while the form is open
    Given plant "Rose" exists with price 12.50 and stock 2
    And plant "Fern" exists with price 8.00 and stock 5
    And I am logged in to the Admin App
    When I open the Sell Plant page
    And I select plant "Rose"
    Given another session sells 2 of "Rose"
    When I enter quantity "1"
    And I click Sell
    Then the alert message "This plant is out of stock" should be displayed
    And the dropdown should not list "Rose"
    And plant "Rose" should have 0 in stock

  @TC_UI_Sales_09
  Scenario: Logged-out visitor is sent to the login page
    Given I am not logged in to the Admin App
    When I navigate directly to "/admin/sales"
    Then I should be redirected to "/admin/login"
    When I navigate directly to "/admin/sales/new"
    Then I should be redirected to "/admin/login"

  @TC_UI_Sales_10
  Scenario: Columns, paging and summary with 12 sales
    Given plant "Rose" exists with price 12.50 and stock 40
    And the Admin has made 11 sales of "Rose"
    And that sale happened at "2026-11-10 06:30:00" UTC
    And the Client has bought 1 of "Rose"
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    Then the columns should be "Plant, Quantity, Total price, Sold date, Customer, Actions"
    And 10 rows should be shown with the summary "Showing 1–10 of 12 sales"
    And every row should show total "12.50" and a Sri Lanka date
    And the newest row should have customer "user" and the others "Admin"
    When I go to page 2
    Then 2 rows should be shown with the summary "Showing 11–12 of 12 sales"
    And the last row should be dated "10 Nov 2026, 12:00"

  @TC_UI_Sales_11
  Scenario: Search is partial and ignores case
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And the Client has bought 1 of "Rose"
    And I am logged in to the Admin App
    When I open the Sales page
    Then the search box placeholder should be "Plant name or username"
    When I search sales for "ROS"
    Then every row should match "ros"
    When I search sales for "admin" and press Enter
    Then every row should have customer "Admin"
    When I search sales for "USE"
    Then every row should match "use"
    When I search sales for "zzzz"
    Then the sales table should say "No sales found"

  @TC_UI_Sales_12
  Scenario: Customer type filter
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And the Client has bought 1 of "Rose"
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    Then the customer type should be "All"
    When I choose customer type "Admin"
    Then every row should have customer "Admin"
    When I choose customer type "Client"
    Then every row should have customer "user"
    When I choose customer type "All"
    Then 2 rows should be shown with the summary "Showing 1–2 of 2 sales"

  @TC_UI_Sales_13
  Scenario: Date range is inclusive and From cannot be after To
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And that sale happened at "2026-11-10 06:30:00" UTC
    And the Admin has sold 1 of "Rose"
    And that sale happened at "2026-11-15 06:30:00" UTC
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    And I filter sales from "2026-11-10" to "2026-11-10"
    Then the rows should be dated "10 Nov 2026"
    When I filter sales from "2026-11-10" to "2026-11-15"
    Then the rows should be dated "15 Nov 2026 and 10 Nov 2026"
    When I filter sales from "2026-11-20" to "2026-11-15"
    Then the Sold to field should show "'Sold to' must be on or after 'Sold from'"
    And the rows should be dated "15 Nov 2026 and 10 Nov 2026"

  @TC_UI_Sales_14
  Scenario: Cancel keeps the sale, Delete removes it and restores stock
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 3 of "Rose"
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    And I click Delete on the sale of "Rose"
    Then the dialog should ask to delete 3 of "Rose" sold to Admin
    When I cancel the dialog
    Then the sale of "Rose" should still be listed
    When I click Delete on the sale of "Rose"
    And I confirm the dialog
    Then the alert message "Sale deleted successfully" should be displayed
    And the sales table should say "No sales found"
    When I open the Sell Plant page
    Then the dropdown should list "Rose" with stock 10

  @TC_UI_Sales_15 @known-bug @BUG_M6_001
  Scenario: Deleting a Client purchase removes it from My Purchases
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Client has bought 2 of "Rose"
    And I am logged in to the Client App
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    And I click Delete on the sale of "Rose"
    Then the dialog should ask to delete 2 of "Rose" sold to user
    When I confirm the dialog
    Then the alert message "Sale deleted successfully" should be displayed
    And My Purchases should not show "Rose"
    And plant "Rose" should have 10 in stock

  @known-bug @BUG_M4_004
  Scenario: Sales page address with From after To shows the date error
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And I am logged in to the Admin App
    When I open the Sales page for plant "Rose" with dates "2026-11-20" to "2026-11-15" in the address
    Then the Sold to field should show "'Sold to' must be on or after 'Sold from'"
    And the sale of "Rose" should still be listed
