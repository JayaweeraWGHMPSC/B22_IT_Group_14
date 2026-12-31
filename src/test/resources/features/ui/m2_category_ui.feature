@ui @m2
Feature: M2 Category Management - UI Automation
  Automates all 15 UI test cases from M2_Category_TestCases - v2.pdf (224103X, Group 14),
  plus a dedicated branding defect check for BUG_M2_002.
  Known defects from BugReport_M2_224103X.pdf are tagged @known-bug with their Bug ID
  and assert the SRS expected behaviour.

  @TC_UI_Category_List_001
  Scenario: Category List page loads with default sort and page size for an Admin
    Given at least 12 categories exist in the system
    And I am logged in to the Admin App
    When I open the Category List page
    Then the Category List table should display at most 10 rows sorted by ID ascending
    And the summary line should show page 1 of at least 12 categories
    And the pagination controls should be displayed

  @TC_UI_Category_Search_001
  Scenario: Admin can search categories using a partial name in lower case
    Given a main category exists via API with key "searchCat"
    And I am logged in to the Admin App
    When I open the Category List page
    And I search for the first 4 characters of "searchCat" in lower case
    Then the Category List table should display category "searchCat"
    And every displayed row name should contain the last search text ignoring case

  @TC_UI_Category_NoData_001 @known-bug @BUG_M2_001
  Scenario: No category found message is shown and Reset clears search box and filters
    Given I am logged in to the Admin App
    When I open the Category List page
    And I search for "zzzz"
    Then the empty message "No category found" should be displayed
    And the summary line should be empty
    When I click the Reset button on the Category List page
    Then the search box should be empty
    And the Category List table should display records again

  @TC_UI_Category_Filter_001
  Scenario: Admin can filter the category list by a parent category
    Given a main category exists via API with key "filterIn"
    And a sub-category exists via API with key "inChild1" under "filterIn"
    And a sub-category exists via API with key "inChild2" under "filterIn"
    And a main category exists via API with key "filterOut"
    And a sub-category exists via API with key "outChild" under "filterOut"
    And I am logged in to the Admin App
    When I open the Category List page
    And I filter the category list by parent "filterIn"
    Then the Category List table should display categories "inChild1" and "inChild2"
    And the Category List table should not display category "outChild"
    And the Category List table should not display category "filterIn"

  @TC_UI_Category_Sort_001
  Scenario: Admin can sort the category list by Parent in descending order
    Given a main category exists via API with key "sortMainA"
    And a main category exists via API with key "sortMainB"
    And a sub-category exists via API with key "sortChildA" under "sortMainA"
    And a sub-category exists via API with key "sortChildB" under "sortMainB"
    And I am logged in to the Admin App
    When I open the Category List page
    And I click the "Parent" column header twice to sort descending
    Then sub-categories should be ordered by Parent name descending with main categories last
    And the "Parent" column header should show a descending sort arrow

  @TC_UI_Category_Add_001
  Scenario: Admin cannot save a category when the Category Name is empty
    Given I am logged in to the Admin App
    When I open the Add Category page
    And I click Save with an empty Category Name
    Then the validation message "Category name is required" should be displayed

  @TC_UI_Category_Add_002
  Scenario: Admin cannot save a category when the Category Name has 2 characters
    Given I am logged in to the Admin App
    When I open the Add Category page
    And I enter Category Name "Fe" and click Save
    Then the validation message "Category name must be between 3 and 10 characters" should be displayed

  @TC_UI_Category_Add_003
  Scenario: Admin can create a main category by leaving the Parent Category empty
    Given I am logged in to the Admin App
    When I open the Add Category page
    And I enter a unique 6-character Category Name with no parent and click Save
    Then I should be redirected to the Category List page
    And the alert message "Category created successfully" should be displayed
    And the newly saved category should appear in the list with "—" as Parent

  @TC_UI_Category_Add_004
  Scenario: Parent Category dropdown lists only main categories on Add Category page
    Given a main category exists via API with key "ddMain"
    And a sub-category exists via API with key "ddSub" under "ddMain"
    And I am logged in to the Admin App
    When I open the Add Category page
    Then the Parent Category dropdown should include "None (main category)" and "ddMain"
    And the Parent Category dropdown should not include "ddSub"

  @TC_UI_Category_Edit_001
  Scenario: Category not found message is displayed for an Edit URL with an unknown ID
    Given I am logged in to the Admin App
    When I open the Edit Category page for ID 99999
    Then the page should display "Category not found"
    And the "Back to Categories" button should be displayed

  @TC_UI_Category_Delete_001
  Scenario: Admin can delete a category with no sub-categories and no plants after confirmation
    Given a main category exists via API with key "delUiCat"
    And I am logged in to the Admin App
    When I open the Category List page
    And I search for category "delUiCat"
    And I click Delete on category "delUiCat"
    Then a confirmation dialog should ask to delete category "delUiCat"
    When I confirm deletion in the dialog
    Then the alert message "Category deleted successfully" should be displayed
    And category "delUiCat" should no longer be displayed in the list

  @TC_UI_Category_Delete_002
  Scenario: Admin cannot delete a sub-category that has 2 plants
    Given a main category exists via API with key "delPMain"
    And a sub-category exists via API with key "delPSub" under "delPMain"
    And 2 plants exist via API under sub-category "delPSub"
    And I am logged in to the Admin App
    When I open the Category List page
    And I search for category "delPSub"
    And I click Delete on category "delPSub"
    And I confirm deletion in the dialog
    Then the alert message "Category cannot be deleted because it has 2 plants." should be displayed
    And the Category List table should display category "delPSub"

  @TC_UI_Category_Access_001
  Scenario: Guest is redirected to the Admin login page when opening Category List
    Given I am not logged in to the Admin App
    When I navigate directly to "/admin/categories"
    Then I should be redirected to "/admin/login"

  @TC_UI_Category_Access_002
  Scenario: Client logged in to the Client App cannot open Add Category page
    Given I am logged in to the Client App
    When I navigate directly to "/admin/categories/add"
    Then I should be redirected to "/admin/login"

  @TC_UI_Category_Access_003
  Scenario: Guest is redirected to the Admin login page when opening Edit Category directly
    Given a main category exists via API with key "guestEditCat"
    And I am not logged in to the Admin App
    When I navigate directly to the Edit Category page for "guestEditCat"
    Then I should be redirected to "/admin/login"

  @known-bug @BUG_M2_002
  Scenario: Admin App top navigation bar displays the correctly spelled application name
    Given I am logged in to the Admin App
    When I open the Category List page
    Then the Admin top bar branding text should be "QA Training App · Admin"
