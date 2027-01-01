@ui @m6
Feature: M6 Common Navigation, Plant Catalog and Plant Details - UI
  UI test cases 01 to 06 from TestCaseDocument_M6_224244E (SRS v2.2).
  Plant and category names get a unique suffix. Where a test needs an exact list, the catalog is
  filtered by the test's own main category, so other plants in the database do not affect it.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug ID is that of the Group 14 final report:
  - BUG_M6_003: the catalog shows an out-of-stock plant as "In Stock" with an enabled Buy button

  Background:
    Given these catalog plants exist under one main category:
      | plant       | price | stock |
      | Rose        | 12.50 | 10    |
      | Fern        | 8.00  | 4     |
      | Cactus Mini | 15.00 | 5     |
      | Moss        | 3.00  | 0     |

  @TC_UI_Catalog_01
  Scenario: Header for a Guest and for a logged-in Client
    When I navigate directly to "/client"
    Then I should be redirected to "/client/plants"
    And the Client header should be green with the logo and "QA Training App"
    And the Client header links should be "Plants, Login, Register"
    And the highlighted Client header link should be "Plants"
    And the Client header should appear on the details page of "Rose", the login page and the registration page
    When I am logged in to the Client App
    Then the Client header links should be "Plants, My Purchases, Logout"
    And the Client header should show the username "user"
    And the highlighted Client header link should be "Plants"
    And the Client header should appear on the Buy page of "Rose"
    When I click "My Purchases" in the Client header
    Then I should be redirected to "/client/purchases"
    And the highlighted Client header link should be "My Purchases"
    When I click "QA Training App" in the Client header
    Then I should be redirected to "/client/plants"
    And the highlighted Client header link should be "Plants"

  @TC_UI_Catalog_02
  Scenario: Catalog shows 12 cards per page with the summary line
    Given the main category has 14 plants in total
    When I open the Plant Catalog for the main category
    Then the catalog should show plants 1 to 12 in name order with the summary "Showing 1–12 of 14 plants"
    And the summary line should be above the cards and the page buttons below them
    And every card should show an icon, a name link, its category path, a price, a badge and a Buy button
    And the card of "Cactus Mini" should show the price "15.00"
    When I go to page 2 of the catalog
    Then the catalog should show plants 13 to 14 in name order with the summary "Showing 13–14 of 14 plants"

  @TC_UI_Catalog_03 @known-bug @BUG_M6_003
  Scenario: Stock badge and Buy button follow the stock rules
    When I open the Plant Catalog for the main category
    Then the cards should show these stock badges:
      | plant       | badge        | color  | buy      |
      | Fern        | Only 4 left  | orange | enabled  |
      | Cactus Mini | In Stock     | green  | enabled  |
      | Moss        | Out of Stock | red    | disabled |

  @TC_UI_Catalog_04
  Scenario: Search, Category and Sort by
    Given plant "Orchid" exists in a second sub-category of the same main category
    When I open the Plant Catalog
    And I search the catalog for "ros"
    Then every card name should contain "ros" and "Rose" should be listed
    When I reset the catalog filters
    Then the Category dropdown should start with "All categories" and list the main category with its sub-categories
    When I choose all plants of the main category in the Category dropdown
    Then the catalog should show "Cactus Mini, Fern, Moss, Orchid, Rose" in this order
    And the Sort by dropdown should offer "Name (A to Z), Name (Z to A), Price (low to high), Price (high to low)"
    And the selected sort should be "Name (A to Z)"
    When I sort the catalog by "Price (high to low)"
    Then the catalog should show "Orchid, Cactus Mini, Rose, Fern, Moss" in this order
    When I search the catalog for "zzzz" and press Enter
    Then the catalog should say "No plants found"

  @TC_UI_Catalog_05
  Scenario: Plant Details and Back to Catalog
    When I open the Plant Catalog
    And I search the catalog for "ros"
    And I open the details of "Rose" from the catalog
    Then the details card should show "Rose" with its category path, price "12.50" and availability "In Stock"
    And the browser tab should be titled with the name of "Rose"
    When I click Back to Catalog
    Then the Plant Catalog should still be searching for "ros"

  @TC_UI_Catalog_06
  Scenario: Guest who clicks Buy returns to the Buy page after login
    When I open the Plant Catalog for the main category
    And I click Buy on the card of "Fern"
    Then I should be redirected to "/client/login"
    When I log in on the Client login page
    Then the Buy Plant page of "Fern" should open
