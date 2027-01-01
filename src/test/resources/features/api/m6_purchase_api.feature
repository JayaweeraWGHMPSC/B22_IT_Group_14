@api @m6
Feature: M6 Buy Plant and My Purchases - API
  API test cases 06 to 14 from TestCaseDocument_M6_224244E (SRS v2.2).
  Plant names get a unique suffix. "john_01" is registered with a unique username.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed:
  - BUG_M6_001: My Purchases also returns the purchases of other Clients
  - BUG_API_002: a registered Client cannot log in
  - BUG_API_003: a purchase does not reduce the stock

  @TC_API_Catalog_06
  Scenario: Client gets the Buy Plant data with the exact stock
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am authenticated as a Client via API
    When I request the Buy Plant data of "Fern"
    Then the response status code should be 200
    And the response should have success true and message "Purchase details retrieved successfully"
    And the Buy Plant data should show "Fern" with unit price "8.00" and 4 available

  @TC_API_Catalog_07 @known-bug @BUG_API_003
  Scenario: Client buys a plant and the Admin sees the sale
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am authenticated as a Client via API
    When I buy 2 of "Fern" via API
    Then the response status code should be 201
    And the response should have success true and message "Purchase completed successfully."
    And the purchase should show "Fern", quantity 2, unit price "8.00", total "16.00" and a UTC date
    And the Admin sales list should show 1 sale of "Fern" to "user"
    And plant "Fern" should have 2 in stock

  # The sheet gives no status code. Swagger lists "quantity above stock" under 400.
  @TC_API_Catalog_08
  Scenario: Quantity above the stock is rejected
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am authenticated as a Client via API
    When I buy 5 of "Fern" via API
    Then the response status code should be 400
    And the response field error for "quantity" should be "Only 4 items available in stock"
    And plant "Fern" should have 4 in stock
    And no sale should exist for "Fern"

  @TC_API_Catalog_09
  Scenario: Out of stock plant cannot be bought
    Given plant "Moss" exists with price 3.00 and stock 0
    And I am authenticated as a Client via API
    When I buy 1 of "Moss" via API
    Then the response status code should be 409
    And the response should have success false and message "This plant is out of stock"
    And no sale should exist for "Moss"

  @TC_API_Catalog_10
  Scenario: Missing, zero and decimal quantities give a validation message
    Given plant "Fern" exists with price 8.00 and stock 4
    And I am authenticated as a Client via API
    When I buy "Fern" via API with the quantity missing
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity is required"
    When I buy "Fern" via API with the quantity 0
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity must be greater than 0"
    When I buy "Fern" via API with the quantity 1.5
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity must be a whole number"
    And plant "Fern" should have 4 in stock

  @TC_API_Catalog_11
  Scenario: Buying and My Purchases need a Client token
    Given plant "Rose" exists with price 12.50 and stock 10
    And I have no authentication token
    When I buy 1 of "Rose" via API
    Then the response status code should be 401
    And the response should have success false and message "Authentication required"
    Given I am authenticated as an Admin via API
    When I buy 1 of "Rose" via API
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"
    When I request My Purchases with the current token
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"
    And plant "Rose" should have 10 in stock

  @TC_API_Catalog_12 @known-bug @BUG_M6_001 @BUG_API_002
  Scenario: Each Client sees only their own purchases
    Given plant "Rose" exists with price 12.50 and stock 10
    And plant "Fern" exists with price 8.00 and stock 4
    And a Client "john_01" is registered
    And the Client has bought 1 of "Rose"
    And the Client has bought 1 of "Fern"
    And that purchase belongs to Client "john_01"
    And I am authenticated as a Client via API
    When I request My Purchases with the current token
    Then the response status code should be 200
    And the response should have success true and message "Purchases retrieved successfully"
    And the returned purchases should include "Rose" but not "Fern"
    Given I am authenticated as Client "john_01" via API
    When I request My Purchases with the current token
    Then the response status code should be 200
    And the response should have success true and message "Purchases retrieved successfully"
    And the returned purchases should be only "Fern"

  @TC_API_Catalog_13
  Scenario: A purchase keeps the price paid after the plant price changes
    Given plant "Fern" exists with price 8.00 and stock 4
    And the Client has bought 2 of "Fern"
    And I am authenticated as a Client via API
    When the Admin changes the price of "Fern" to 10.00
    And I request My Purchases with the current token
    Then the returned purchase of "Fern" should show unit price "8.00" and total "16.00"

  @TC_API_Catalog_14 @known-bug @BUG_API_003
  Scenario: Stock never goes negative when 6 purchases are sent at once
    Given plant "Race" exists with price 5.00 and stock 3
    And I am authenticated as a Client via API
    When I send 6 purchases of 1 "Race" at the same time
    Then 3 purchases should succeed and 3 should fail with 409 "This plant is out of stock"
    And plant "Race" should have 0 in stock
    And the Admin sales list should show 3 sales of "Race" to "user"
