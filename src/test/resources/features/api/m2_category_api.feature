@api @m2
Feature: M2 Category Management - API Automation
  Automates all 15 API test cases from M2_Category_TestCases - v2.pdf (224103X, Group 14).
  Known defects from BugReport_M2_224103X.pdf are tagged @known-bug with their Bug ID
  and assert the SRS expected behaviour.

  @TC_API_Category_Create_001
  Scenario: Admin can create a main category using a valid name and null parent
    Given I am authenticated as an Admin via API
    When I send a POST request to create a main category named with a unique 6-character name
    Then the response status code should be 201
    And the response should have success true and message "Category created successfully"
    And the created category response should contain an id and the requested name with no parent

  @TC_API_Category_Create_002
  Scenario: Admin can create a sub-category under an existing main category
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "parent"
    When I send a POST request to create a sub-category under "parent" with a unique 6-character name
    Then the response status code should be 201
    And the response should have success true and message "Category created successfully"
    And the created category response should contain the requested name under parent "parent"

  @TC_API_Category_Create_003
  Scenario: Admin cannot create a category when the name has 11 characters
    Given I am authenticated as an Admin via API
    When I send a POST request to create a main category named "Houseplants"
    Then the response status code should be 400
    And the response field error for "name" should be "Category name must be between 3 and 10 characters"

  @TC_API_Category_Create_004
  Scenario: Admin cannot create a duplicate category name in a different case under the same parent
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "dupBase"
    When I send a POST request to create a main category with the uppercase name of "dupBase"
    Then the response status code should be 409
    And the response should have success false and message "Validation failed"
    And the response field error for "name" should be "Category name already exists"

  @TC_API_Category_Create_005
  Scenario: Admin cannot create a category when the selected parent is a sub-category
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "lvl1"
    And a sub-category exists via API with key "lvl2" under "lvl1"
    When I send a POST request to create a sub-category under "lvl2" named "Cacti"
    Then the response status code should be 400
    And the response field error for "parentId" should be "Parent category must be a main category"

  @TC_API_Category_Update_001
  Scenario: Admin cannot update a category to be its own parent
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "selfCat"
    When I send a PUT request to update category "selfCat" with itself as parentId
    Then the response status code should be 400
    And the response field error for "parentId" should be "A category cannot be its own parent"

  @TC_API_Category_Delete_001
  Scenario: Admin cannot delete a main category that has one sub-category
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "parentWithOne"
    And a sub-category exists via API with key "onlyChild" under "parentWithOne"
    When I send a DELETE request for category "parentWithOne"
    Then the response status code should be 409
    And the response should have success false and message "Category cannot be deleted because it has 1 sub-category."
    And category "parentWithOne" should still exist via Admin GET

  @TC_API_Category_Delete_002
  Scenario: Admin can delete a category that has no sub-categories and no plants
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "emptyCat"
    When I send a DELETE request for category "emptyCat"
    Then the response status code should be 200
    And the response should have success true and message "Category deleted successfully"
    And a follow-up GET for category "emptyCat" should return 404 with message "Category not found"

  @TC_API_Plant_Create_001 @known-bug @BUG_API_001
  Scenario: Admin cannot create a plant when the price is 0
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "plantParent"
    And a sub-category exists via API with key "plantSub" under "plantParent"
    When I send a POST request to create a plant under "plantSub" with price 0 and quantity 5
    Then the response status code should be 400
    And the response should have success false and message "Validation failed"
    And the response field error for "price" should be "Price must be greater than 0"

  @TC_API_Category_List_001
  Scenario: Admin cannot retrieve the category list when page size is above 100
    Given I am authenticated as an Admin via API
    When I send a GET request to list categories with page 1 and size 101
    Then the response status code should be 400
    And the response should have success false and message "Size must be between 1 and 100"

  @TC_API_Category_Access_001
  Scenario: Client cannot create a category using a Client token
    Given I am authenticated as a Client via API
    When I send a POST request to create a main category with a unique 6-character name
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"

  @TC_API_Category_Access_002
  Scenario: Guest cannot retrieve the category list without a token
    Given I have no authentication token
    When I send a GET request to list categories without query parameters
    Then the response status code should be 401
    And the response should have success false and message "Authentication required"

  @TC_API_Category_Access_003
  Scenario: Client cannot delete a category using a Client token
    Given an Admin creates a main category with key "protectedCat" via API
    And I am authenticated as a Client via API
    When I send a DELETE request for category "protectedCat"
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"
    And category "protectedCat" should still exist via Admin GET

  @TC_API_Auth_Client_Login_001 @known-bug @BUG_API_002
  Scenario: Newly registered active Client can log in using valid credentials
    Given a new Client account is registered via API with valid unique details
    When I send a POST request to Client login with the newly registered credentials
    Then the response status code should be 200
    And the response should have success true and message "Login successful"
    And the response should contain a non-empty bearer token

  @TC_API_Client_Purchase_001 @known-bug @BUG_API_003
  Scenario: Client purchase reduces the plant available stock quantity
    Given an Admin creates a main category "buyParent", sub-category "buySub", and plant "buyPlant" with price 18.50 and quantity 3
    And I am authenticated as a Client via API
    When I send a POST request to purchase quantity 1 of plant "buyPlant"
    Then the response status code should be 201
    And the response should have success true and message "Purchase completed successfully."
    And GET public plant details for "buyPlant" should show availableQuantity 2 and stockLabel "Only 2 left"
