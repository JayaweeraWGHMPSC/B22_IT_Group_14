@ui @m6
Feature: M6 Buy Plant and My Purchases - UI
  UI test cases 07 to 16 from TestCaseDocument_M6_224244E (SRS v2.2).
  Plant names get a unique suffix. "john_01" is registered with a unique username.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug IDs are those of the Group 14 final report:
  - BUG_M6_001: a purchase does not reduce the stock
  - BUG_M6_002: My Purchases also shows the purchases of other Clients
  - BUG_M6_004: My Purchases does not show the purchase date in Sri Lanka time
  - BUG_M6_005: quantity 0 shows "Quantity must be at least 1" on the Buy Plant page
  In these scenarios the failing check comes last where possible, so the other checks still run.

  @TC_UI_Catalog_07
  Scenario: Guest who opens My Purchases returns there after login
    When I navigate directly to "/client/purchases"
    Then I should be redirected to "/client/login"
    When I log in on the Client login page
    Then I should be redirected to "/client/purchases"
    And the My Purchases page should open

  @TC_UI_Catalog_08
  Scenario: Buy Plant page shows the plant and updates the Total Price
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am logged in to the Client App
    When I open the Buy page of "Fern"
    Then the page title should be "Buy Plant" and the card should show "Fern", Unit Price "8.00" and Available Stock "4"
    And the card should have the buttons "Confirm Purchase" and "Cancel"
    And the quantity should be "1" and the Total Price "8.00"
    When I enter quantity "3"
    Then the Total Price should be "24.00"
    When I enter quantity "abc"
    Then the Total Price should be "–"

  @TC_UI_Catalog_09 @known-bug @BUG_M6_001
  Scenario: Client buys 2 of 4 plants
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am logged in to the Client App
    When I open the Buy page of "Fern"
    And I enter quantity "2"
    And I confirm the purchase of "Fern"
    Then I should be redirected to "/client/purchases"
    And the alert message "Purchase completed successfully." should be displayed
    And the newest purchase should be "Fern", quantity 2, unit price "8.00", total "16.00"
    And the Admin sales list should show 1 sale of "Fern" to "user"
    And plant "Fern" should have 2 in stock

  @TC_UI_Catalog_10 @known-bug @BUG_M6_005
  Scenario: Quantity messages on the Buy Plant page
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am logged in to the Client App
    When I open the Buy page of "Fern"
    And I enter quantity "1.5"
    And I confirm the purchase of "Fern"
    Then the Quantity field should show "Quantity must be a whole number"
    When I enter quantity ""
    And I confirm the purchase of "Fern"
    Then the Quantity field should show "Quantity is required"
    When I enter quantity "5"
    And I confirm the purchase of "Fern"
    Then the Quantity field should show "Only 4 items available in stock"
    And plant "Fern" should have 4 in stock
    And no sale should exist for "Fern"
    When I enter quantity "0"
    And I confirm the purchase of "Fern"
    Then the Quantity field should show "Quantity must be greater than 0"

  @TC_UI_Catalog_11
  Scenario: Buy page of an out-of-stock plant
    Given plant "Moss" exists with price 3.00 and stock 0
    And I am logged in to the Client App
    When I open the Buy page of "Moss"
    Then a yellow banner in the card should say "This plant is out of stock"
    And the Confirm Purchase button should be disabled

  @TC_UI_Catalog_12
  Scenario: Stock drops after the Buy page was opened
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am logged in to the Client App
    When I open the Buy page of "Fern"
    And the Admin has sold 3 of "Fern"
    And I enter quantity "3"
    And I confirm the purchase of "Fern"
    Then the Quantity field should show "Only 1 items available in stock"
    And the Buy page of "Fern" should now show Available Stock "1"
    And plant "Fern" should have 1 in stock

  @TC_UI_Catalog_13
  Scenario: Unknown plant on the Buy page, and Cancel
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am logged in to the Client App
    When I navigate directly to "/client/plants/999999/buy"
    Then the Buy page should only say "Plant not found" with the button "Back to Catalog"
    When I open the Buy page of "Fern"
    And I click Cancel on the Buy page
    Then the Plant Details page of "Fern" should open

  # john_01's purchase is the oldest, so if it is shown by mistake the three newest rows stay the same.
  @TC_UI_Catalog_14 @known-bug @BUG_M6_002
  Scenario: My Purchases table, sorting and own purchases only
    Given plant "Orchid" exists with price 20.00 and stock 10
    And plant "Rose" exists with price 12.50 and stock 10
    And plant "Fern" exists with price 8.00 and stock 4
    And plant "Cactus Mini" exists with price 15.00 and stock 5
    And a Client "john_01" is registered like on the web page
    And Client "john_01" has bought 1 of "Orchid"
    And the Client has bought 1 of "Rose"
    And the Client has bought 3 of "Fern"
    And the Client has bought 2 of "Cactus Mini"
    And I am logged in to the Client App
    When I open My Purchases
    Then the highlighted Client header link should be "My Purchases"
    And the purchases table should have the columns "Plant, Quantity, Unit Price, Total Price, Purchase Date"
    And the newest purchases should be "Cactus Mini, Fern, Rose" in this order
    And the purchases should be sorted by "Purchase Date" descending
    And only the headers "Plant, Quantity, Total Price, Purchase Date" should be clickable
    When I click the purchases header "Plant"
    Then the purchases should be sorted by "Plant" ascending
    When I click the purchases header "Quantity"
    Then the purchases should be sorted by "Quantity" ascending
    When I click the purchases header "Total Price"
    Then the purchases should be sorted by "Total Price" ascending
    When I click the purchases header "Total Price"
    Then the purchases should be sorted by "Total Price" descending
    And the purchases should have no edit or cancel action
    When I open My Purchases
    And I click the plant name "Rose" in My Purchases
    Then the Plant Details page of "Rose" should open
    And the loaded purchases should not include "Orchid"

  # The Admin part runs first because john_01's check fails (BUG_M6_002).
  # "user" keeps the Fern purchase, so there is always a purchase that john_01 must not see.
  @TC_UI_Catalog_15 @known-bug @BUG_M6_002
  Scenario: Deleted sale disappears, and a Client without purchases sees the empty message
    Given plant "Rose" exists with price 12.50 and stock 10
    And a Client "john_01" is registered like on the web page
    And plant "Fern" exists with price 8.00 and stock 4
    And the Client has bought 1 of "Fern"
    And the Client has bought 1 of "Rose"
    And I am logged in to the Client App
    When I open My Purchases
    Then the newest purchases should be "Rose, Fern" in this order
    Given I am logged in to the Admin App
    When I open the Sales page for plant "Rose"
    And I click Delete on the sale of "Rose"
    And I confirm the dialog
    Then the alert message "Sale deleted successfully" should be displayed
    And the loaded purchases should not include "Rose"
    When I log out and log in to the Client App as Client "john_01"
    Then My Purchases should be empty with the message "You have not made any purchases yet."
    And the "Browse plants" button should open the Plant Catalog

  # Same bug as the extra M4 scenario tagged BUG_M4_002.
  @TC_UI_Catalog_16 @known-bug @BUG_M6_004
  Scenario: Purchase Date is shown in Sri Lanka time
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Client has bought 1 of "Rose"
    And that sale happened at "2026-11-25 19:00:00" UTC
    And I am logged in to the Client App
    Then My Purchases should show "Rose" bought on "26 Nov 2026, 00:30"
