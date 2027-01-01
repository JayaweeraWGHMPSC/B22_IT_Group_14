@api @m4
Feature: M4 Sales Management and Sell Plant - API
  15 API test cases from TestCaseDocument_M4_224052M (SRS v2.2),
  plus one extra check for BUG_M4_002.

  Background:
    Given I am authenticated as an Admin via API

  @TC_API_Sales_01
  Scenario: Admin sells part of the stock
    Given plant "Rose" exists with price 12.50 and stock 10
    When I sell 3 of "Rose" via API
    Then the response status code should be 201
    And the response should have success true and message "Sale completed successfully"
    And the sale should show plant "Rose", quantity 3, unit price 12.50, total 37.50, customer Admin
    And plant "Rose" should have 7 in stock

  @TC_API_Sales_02
  Scenario: Selling all the stock removes the plant from the in-stock list
    Given plant "Fern" exists with price 8.00 and stock 5
    When I sell 5 of "Fern" via API
    Then the response status code should be 201
    And the response should have success true and message "Sale completed successfully"
    And the sale total should be 40.00
    And plant "Fern" should have 0 in stock
    And plant "Fern" should not be in the in-stock list

  @TC_API_Sales_03
  Scenario: Quantity one above the stock is rejected
    Given plant "Fern" exists with price 8.00 and stock 5
    When I sell 6 of "Fern" via API
    Then the response status code should be 400
    And the response field error for "quantity" should be "Only 5 items available in stock"
    And plant "Fern" should have 5 in stock

  @TC_API_Sales_04
  Scenario: Out of stock plant cannot be sold
    Given plant "Cactus" exists with price 15.00 and stock 0
    When I sell 1 of "Cactus" via API
    Then the response status code should be 409
    And the response should have success false and message "This plant is out of stock"
    And plant "Cactus" should have 0 in stock

  @TC_API_Sales_05
  Scenario Outline: Quantity <quantity> is rejected
    Given plant "Rose" exists with price 12.50 and stock 10
    When I sell <quantity> of "Rose" via API
    Then the response status code should be 400
    And the response should have success false and message "Validation failed"
    And the response field error for "quantity" should be "Quantity must be greater than 0"
    And plant "Rose" should have 10 in stock

    Examples:
      | quantity |
      | 0        |
      | -1       |

  @TC_API_Sales_06
  Scenario: Empty request body
    When I send a sale with an empty body
    Then the response status code should be 400
    And the response should have success false and message "Validation failed"
    And the response field error for "plantId" should be "Plant is required"
    And the response field error for "quantity" should be "Quantity is required"

  @TC_API_Sales_07
  Scenario: Decimal quantity
    Given plant "Rose" exists with price 12.50 and stock 10
    When I sell a decimal quantity 2.5 of "Rose" via API
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity must be a whole number"
    And plant "Rose" should have 10 in stock

  # Swagger lists this under 400, but the final report follows SRS 4.6, which says 404.
  @TC_API_Sales_08 @known-bug @BUG_M4_001
  Scenario: Unknown plant ID
    When I sell 1 of the plant ID 999999 via API
    Then the response status code should be 404
    And the response should have success false and message "Plant not found"

  @TC_API_Sales_09
  Scenario: Client token cannot create or list sales
    Given plant "Rose" exists with price 12.50 and stock 10
    And I am authenticated as a Client via API
    When I sell 1 of "Rose" via API
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"
    And listing sales with the current token should return 403
    And plant "Rose" should have 10 in stock

  @TC_API_Sales_10
  Scenario: Default list is 10 per page, newest first
    Given plant "Rose" exists with price 12.50 and stock 20
    And the Admin has made 10 sales of "Rose"
    And the Client has bought 1 of "Rose"
    When I request the sales list
    Then the response status code should be 200
    And the response should have success true and message "Sales retrieved successfully"
    And the list should hold 10 sales, newest first, each with the right total
    And the list should include customers "Admin" and "user"

  @TC_API_Sales_11
  Scenario: Customer type filter
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And the Client has bought 1 of "Rose"
    Then filtering "Rose" sales by customer type CLIENT should return only "user"
    And filtering "Rose" sales by customer type ADMIN should return only "Admin"
    And filtering "Rose" sales by customer type ALL should return only "Admin,user"

  @TC_API_Sales_12
  Scenario: Sold from after sold to
    When I request the sales list from "2026-11-27" to "2026-11-26"
    Then the response status code should be 400
    And the response should have success false and message "soldFrom must be on or before soldTo"

  @TC_API_Sales_13
  Scenario: Deleting a sale puts the stock back
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 3 of "Rose"
    When I delete that sale via API
    Then the response status code should be 200
    And the response should have success true and message "Sale deleted successfully"
    And plant "Rose" should have 10 in stock
    And that sale should no longer be listed

  @TC_API_Sales_14
  Scenario: Date filter uses Sri Lanka calendar days
    Given plant "Rose" exists with price 12.50 and stock 10
    And the Admin has sold 1 of "Rose"
    And that sale happened at "2026-11-25 19:00:00" UTC
    When I request the sales list from "2026-11-26" to "2026-11-26"
    Then that sale should be in the list: yes
    And that sale should have sold date "2026-11-25T19:00:00Z"
    When I request the sales list from "2026-11-25" to "2026-11-25"
    Then that sale should be in the list: no

  @TC_API_Sales_15 @known-bug @BUG_M4_003
  Scenario: Same sale deleted by 5 requests at once
    Given plant "FernMini" exists with price 8.00 and stock 10
    Then deleting a sale of 4 "FernMini" 5 times at once should succeed once and give "Sale not found" to the rest

  @known-bug @BUG_M4_002
  Scenario: Quantity above the whole-number range shows a quantity error
    Given plant "Rose" exists with price 12.50 and stock 10
    When I sell the large quantity 2147483648 of "Rose" via API
    Then the response status code should be 400
    And the response should have an error for the quantity field
