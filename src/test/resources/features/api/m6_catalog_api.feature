@api @m6
Feature: M6 Plant Catalog and Plant Details - API
  API test cases 01 to 05 from TestCaseDocument_M6_224244E (SRS v2.2).
  Plant and category names get a unique suffix, and lists are filtered by the test's own
  main category, so other plants in the database do not affect the results.

  Background:
    Given these catalog plants exist under one main category:
      | plant       | price | stock |
      | Rose        | 12.50 | 10    |
      | Fern        | 8.00  | 4     |
      | Cactus Mini | 15.00 | 5     |
      | Moss        | 3.00  | 0     |

  @TC_API_Catalog_01
  Scenario: Guest lists the catalog, 12 per page and sorted by name
    Given the main category has 14 plants in total
    When I request the catalog without a token
    Then the response status code should be 200
    And the response should have success true and message "Plants retrieved successfully"
    And the catalog page should hold 12 plants
    When I request page 1 of the catalog for the main category
    Then the catalog page should hold 12 plants
    When I request page 2 of the catalog for the main category
    Then the catalog page should hold 2 plants
    And both pages together should list all 14 plants sorted by name
    And the catalog price of "Rose" should be written as "12.50"

  @TC_API_Catalog_02
  Scenario: Stock status, label, quantity and canBuy follow the stock rules
    When I request page 1 of the catalog for the main category
    Then the catalog should show this stock information:
      | plant       | stockStatus  | stockLabel   | availableQuantity | canBuy |
      | Moss        | OUT_OF_STOCK | Out of Stock |                   | false  |
      | Fern        | LOW_STOCK    | Only 4 left  | 4                 | true   |
      | Cactus Mini | IN_STOCK     | In Stock     |                   | true   |

  @TC_API_Catalog_03
  Scenario: Category filter works for main categories and sub-categories
    Given plant "Orchid" exists in a second sub-category of the same main category
    When I filter the catalog by the main category
    Then the catalog should list only "Cactus Mini, Fern, Moss, Orchid, Rose"
    When I filter the catalog by the sub-category of "Rose"
    Then the catalog should list only "Cactus Mini, Fern, Moss, Rose"
    When I filter the catalog by the sub-category of "Orchid"
    Then the catalog should list only "Orchid"

  @TC_API_Catalog_04
  Scenario: Guest opens the details of an existing plant
    When I request the public details of plant "Rose"
    Then the response status code should be 200
    And the response should have success true and message "Plant retrieved successfully"
    And the details should show "Rose" with price "12.50", stock status "IN_STOCK" and its category path

  @TC_API_Catalog_05
  Scenario: Details of an unknown plant ID
    When I request the public details of plant ID 999999
    Then the response status code should be 404
    And the response should have success false and message "Plant not found"
