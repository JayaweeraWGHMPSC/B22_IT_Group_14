@api @m3
Feature: M3 Plant Management - API Automation
  The 15 API test cases from TestCaseDocument_M3_224094R (224094R, Group 14).
  Test data gets a random part in its name so it never clashes with data already in the app.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug IDs are those of the Group 14 final report:
  - BUG_M3_001: price 0 is accepted (also tagged BUG_API_001 in M2)
  - BUG_M3_002: paging skips a plant between two pages
  - BUG_M3_003: each emoji in the plant name counts as 2 characters
  TC_API_Plant_13 and TC_API_Plant_15 also fail, but their defects are not in the final report.

  Background:
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "Indoor"
    And a sub-category exists via API with key "Cactus" under "Indoor"

  @TC_API_Plant_01
  Scenario: Admin can create a plant and the price is saved with two decimals
    When I create plant "Snake Plant" under "Cactus" with price 12.5 and quantity 10
    Then the response status code should be 201
    And the response should have success true and message "Plant created successfully"
    And the plant in the response should have the requested name, price "12.50" and quantity 10
    And the plant in the response should have low stock false
    And the plant in the response should be in category "Cactus" under "Indoor"

  @TC_API_Plant_02
  Scenario: Required messages when every field is missing
    When I create a plant with an empty body
    Then the response status code should be 400
    And the response field error for "name" should be "Plant name is required"
    And the response field error for "categoryId" should be "Category is required"
    And the response field error for "price" should be "Price is required"
    And the response field error for "quantity" should be "Quantity is required"

  @TC_API_Plant_03
  Scenario: Plant name must have 3 to 25 characters
    When I create a plant under "Cactus" with a name of 2 characters
    Then the response status code should be 400
    And the response field error for "name" should be "Plant name must be between 3 and 25 characters"
    When I create a plant under "Cactus" with a name of 26 characters
    Then the response status code should be 400
    And the response field error for "name" should be "Plant name must be between 3 and 25 characters"
    When I create a plant under "Cactus" with a name of 3 characters
    Then the response status code should be 201
    When I create a plant under "Cactus" with a name of 25 characters
    Then the response status code should be 201

  @TC_API_Plant_04
  Scenario: Same plant name in a different case is a duplicate
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    When I create a plant under "Cactus" with the upper case name of "Rose"
    Then the response status code should be 409
    And the response field error for "name" should be "Plant name already exists"

  @TC_API_Plant_05 @known-bug @BUG_M3_001
  Scenario: Price must be greater than 0
    When I create plant "Price" under "Cactus" with price 0 and quantity 10
    Then the response status code should be 400
    And the response field error for "price" should be "Price must be greater than 0"
    When I create plant "Price" under "Cactus" with price -5 and quantity 10
    Then the response status code should be 400
    And the response field error for "price" should be "Price must be greater than 0"

  @TC_API_Plant_06
  Scenario: Highest allowed price is 10000.00
    When I create plant "Max Price" under "Cactus" with price 10000.00 and quantity 10
    Then the response status code should be 201
    And the plant in the response should have the requested name, price "10000.00" and quantity 10
    When I create plant "Max Price" under "Cactus" with price 10000.01 and quantity 10
    Then the response status code should be 400
    And the response field error for "price" should be "Price cannot exceed 10000.00"

  @TC_API_Plant_07
  Scenario: Price has at most 2 decimals, trailing zeros and text prices are accepted
    When I create plant "Decimals" under "Cactus" with price 12.345 and quantity 10
    Then the response status code should be 400
    And the response field error for "price" should be "Price can have at most 2 decimal places"
    When I create plant "Decimals" under "Cactus" with price 10.500 and quantity 10
    Then the response status code should be 201
    And the plant in the response should have the requested name, price "10.50" and quantity 10
    When I create plant "Decimals" under "Cactus" with price "7.00" and quantity 10
    Then the response status code should be 201
    And the plant in the response should have the requested name, price "7.00" and quantity 10

  @TC_API_Plant_08
  Scenario: Quantity can be 0 but not negative or decimal
    When I create plant "Quantity" under "Cactus" with price 5 and quantity 0
    Then the response status code should be 201
    When I create plant "Quantity" under "Cactus" with price 5 and quantity -1
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity cannot be negative"
    When I create plant "Quantity" under "Cactus" with price 5 and quantity 2.5
    Then the response status code should be 400
    And the response field error for "quantity" should be "Quantity must be a whole number"

  @TC_API_Plant_09
  Scenario: Plant cannot be created in a main category
    When I create plant "Snake Plant" under "Indoor" with price 12.5 and quantity 10
    Then the response status code should be 400
    And the response field error for "categoryId" should be "Category must be a sub-category"

  @TC_API_Plant_10
  Scenario: Admin can update a plant
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    When I update plant "Rose" under "Cactus" to price 20 and quantity 3
    Then the response status code should be 200
    And the response should have success true and message "Plant updated successfully"
    And the updated plant should have price "20.00" and quantity 3
    And the plant in the response should have low stock true

  @TC_API_Plant_11
  Scenario: Plant with a sale cannot be deleted
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And the Admin sells 1 of plant "Rose"
    When I delete plant "Rose" via API
    Then the response status code should be 409
    And the response should have success false and message "Plant cannot be deleted because it has sales records."
    And plant "Rose" should still exist via API

  # The last step checks BUG_M3_002, so the other checks still run first.
  @TC_API_Plant_12 @known-bug @BUG_M3_002
  Scenario: Plant list defaults, search, category filter and sorting
    Given a sub-category exists via API with key "Ferns" under "Indoor"
    And a main category exists via API with key "Outdoor"
    And a sub-category exists via API with key "Shrubs" under "Outdoor"
    And a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And a plant "Fern" with price 8 and quantity 4 exists under "Ferns"
    And a plant "Tulip" with price 30 and quantity 6 exists under "Cactus"
    And 11 plants with different prices exist under "Shrubs"
    When I request the plant list
    Then the response status code should be 200
    And the response should have success true and message "Plants retrieved successfully"
    And the plant list should hold 10 plants with page size 10
    When I request the plant list for category "Shrubs"
    Then the plant list should hold 10 plants with page size 10
    And the plant list should be sorted by name ascending
    When I request the plant list with search "ROS"
    Then the plant list should contain "Rose"
    And every listed plant name should contain "ROS" ignoring case
    When I request the plant list for category "Indoor"
    Then the plant list should contain only "Rose, Fern, Tulip"
    When I request the plant list for category "Cactus"
    Then the plant list should contain only "Rose, Tulip"
    When I request the plant list for category "Indoor" sorted by price descending
    Then the plant list should be sorted by price descending
    And every plant of "Shrubs" should be on exactly one page of the plant list

  @TC_API_Plant_13 @known-bug
  Scenario: Names that differ only by an accent are different names
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And a plant "Cactus Mini" with price 12.5 and quantity 10 exists under "Cactus"
    When I create a plant under "Cactus" named like "Rose" but with "Rose" written as "Rosé"
    Then the response status code should be 201
    When I create a plant under "Cactus" named like "Cactus Mini" but with "Cactus" written as "Cáctus"
    Then the response status code should be 201

  @TC_API_Plant_14 @known-bug @BUG_M3_003
  Scenario: Name length counts an emoji as one character
    When I create a plant under "Cactus" with a name of 13 emoji
    Then the response status code should be 201
    When I create a plant under "Cactus" with a name of 2 emoji
    Then the response status code should be 400
    And the response field error for "name" should be "Plant name must be between 3 and 25 characters"

  @TC_API_Plant_15 @known-bug
  Scenario: Quantity above the whole-number range shows a field message
    When I create plant "Big Quantity" under "Cactus" with price 5 and quantity 99999999999
    Then the response status code should be 400
    And the requested plant should not exist
    And the response should have success false and message "Validation failed"
    And the response should have a message for the "quantity" field
