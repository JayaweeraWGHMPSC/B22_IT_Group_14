@ui @m3
Feature: M3 Plant Management - UI Automation
  The 15 UI test cases from TestCaseDocument_M3_224094R (224094R, Group 14).
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug IDs are those of the Group 14 final report:
  - BUG_M3_001: price 0 is accepted (also tagged BUG_API_001 in M2)
  - BUG_M3_004: the Low badge is shown for quantity 5 (also tagged BUG_M1_003 in M1)
  - BUG_M3_005: page=2abc in the address opens page 2 instead of page 1
  Every scenario makes its own categories and plants and filters the list by them,
  so data already in the app does not change the result.

  Background:
    Given a main category exists via API with key "Indoor"
    And a sub-category exists via API with key "Cactus" under "Indoor"
    And I am logged in to the Admin App

  @TC_UI_Plant_01
  Scenario: Plant list shows the columns, two-decimal prices and the Low badge
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And a plant "Fern" with price 8 and quantity 4 exists under "Cactus"
    When I open the Plant List page
    Then the browser tab title should be "Plants | QA Training App Admin"
    And the "Plants" menu item should be highlighted
    And the plant columns should be "Name, Category, Price, Quantity, Actions"
    When I filter the plant list by sub-category "Cactus"
    Then the plant list should show "Rose" in "Cactus" under "Indoor" with price "12.50" and quantity "10"
    And the plant list should show "Fern" in "Cactus" under "Indoor" with price "8.00" and quantity "4"
    And "Fern" should have a yellow Low badge
    And "Rose" should have no Low badge
    And the Add Plant button and the Edit and Delete actions should be displayed

  @TC_UI_Plant_02 @known-bug @BUG_M3_004
  Scenario: Low badge is shown for quantity 0 and 4 but not for 5
    Given a plant "Zero" with price 5 and quantity 0 exists under "Cactus"
    And a plant "Four" with price 5 and quantity 4 exists under "Cactus"
    And a plant "Five" with price 5 and quantity 5 exists under "Cactus"
    When I open the Plant List page
    And I filter the plant list by sub-category "Cactus"
    Then "Zero" should have a yellow Low badge
    And "Four" should have a yellow Low badge
    And "Five" should have no Low badge

  @TC_UI_Plant_03
  Scenario: Admin can search and sort plants
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And a plant "Fern" with price 8 and quantity 4 exists under "Cactus"
    And a plant "Tulip" with price 30 and quantity 7 exists under "Cactus"
    When I open the Plant List page
    And I filter the plant list by sub-category "Cactus"
    And I search plants for "ROS"
    Then the plant list should show only "Rose"
    When I clear the plant search and press Enter
    Then the plant list should show only "Rose, Fern, Tulip"
    And the displayed plants should be sorted by name ascending
    And the "Name" header should show an arrow pointing up
    When I click the "Price" header of the plant list
    And I click the "Price" header of the plant list
    Then the displayed plants should be sorted by price descending
    And the "Price" header should show an arrow pointing down
    When I click the "Quantity" header of the plant list
    Then the displayed plants should be sorted by quantity ascending
    And the "Quantity" header should show an arrow pointing up
    And the "Category" header of the plant list should not be clickable
    And the "Actions" header of the plant list should not be clickable
    When I search plants for "zzzz"
    Then the plant list should say "No plants found" with an empty summary line

  @TC_UI_Plant_04
  Scenario: Category filter groups sub-categories under their main category
    Given a sub-category exists via API with key "Fern" under "Indoor"
    And a main category exists via API with key "Outdoor"
    And a sub-category exists via API with key "Shrub" under "Outdoor"
    And a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And a plant "Boston" with price 8 and quantity 4 exists under "Fern"
    And a plant "Lilac" with price 9 and quantity 6 exists under "Shrub"
    When I open the Plant List page
    Then the category filter should start with "All"
    And the category filter should group "Cactus, Fern" under "Indoor" after the All option
    And the category filter should group "Shrub" under "Outdoor" after the All option
    When I filter the plant list by sub-category "Cactus"
    Then the plant list should show only "Rose"
    When I filter the plant list by All "Indoor"
    Then the plant list should show only "Rose, Boston"

  @TC_UI_Plant_05
  Scenario: Admin can add a plant
    When I open the Add Plant page
    And I fill the plant form with name "Snake Plant", category "Cactus", price "12.5" and quantity "10"
    And I save the plant form
    Then I should be back on the plant list with the message "Plant created successfully"
    And the saved plant should be listed with price "12.50" and quantity "10"

  @TC_UI_Plant_06
  Scenario: Category dropdown lists only sub-categories, grouped by main category
    Given a main category exists via API with key "Outdoor"
    And a sub-category exists via API with key "Rose" under "Outdoor"
    When I open the Add Plant page
    Then the plant category dropdown should start with "Select a category"
    And the plant category dropdown should list "Cactus" under "Indoor"
    And the plant category dropdown should list "Rose" under "Outdoor"
    And the plant category dropdown should not offer main category "Indoor"
    And the plant category dropdown should not offer main category "Outdoor"

  @TC_UI_Plant_07
  Scenario: Required messages when the form is empty
    When I open the Add Plant page
    And I save the plant form
    Then the plant Name should show the red message "Plant name is required"
    And the plant Category should show the red message "Category is required"
    And the plant Price should show the red message "Price is required"
    And the plant Quantity should show the red message "Quantity is required"

  @TC_UI_Plant_08
  Scenario: Name length and duplicate messages
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    When I open the Add Plant page
    And I fill the plant form with name "Name", category "Cactus", price "12.5" and quantity "10"
    And I enter a plant name of 2 characters
    And I save the plant form
    Then the plant Name should show the red message "Plant name must be between 3 and 25 characters"
    When I enter a plant name of 26 characters
    Then the whole plant name should be in the field
    When I save the plant form
    Then the plant Name should show the red message "Plant name must be between 3 and 25 characters"
    When I enter the upper case name of "Rose"
    And I save the plant form
    Then the plant Name should show the red message "Plant name already exists"
    When I enter a plant name of 3 characters
    And I save the plant form
    Then I should be back on the plant list with the message "Plant created successfully"

  @TC_UI_Plant_09 @known-bug @BUG_M3_001
  Scenario: Price messages and the highest allowed price
    When I open the Add Plant page
    And I fill the plant form with name "Price", category "Cactus", price "0" and quantity "10"
    And I save the plant form
    Then the plant Price should show the red message "Price must be greater than 0"
    When I enter plant Price "10000.01"
    And I save the plant form
    Then the plant Price should show the red message "Price cannot exceed 10000.00"
    When I enter plant Price "12.345"
    And I save the plant form
    Then the plant Price should show the red message "Price can have at most 2 decimal places"
    When I enter plant Price "abc"
    And I save the plant form
    Then the plant Price should show the red message "Price must be a number"
    When I enter plant Price "10000.00"
    And I save the plant form
    Then I should be back on the plant list with the message "Plant created successfully"
    And the saved plant should be listed with price "10,000.00" and quantity "10"

  # The last steps check BUG_M3_005, so the other checks still run first.
  @TC_UI_Plant_10 @known-bug @BUG_M3_005
  Scenario: Search, filter, sort and page are kept after a refresh and Back
    Given 12 plants with different prices exist under "Cactus"
    When I open the Plant List page
    And I filter the plant list by sub-category "Cactus"
    And I search for the plants of "Cactus"
    And I click the "Price" header of the plant list
    And I go to page 2 of the plant list
    Then page 2 of the plants of "Cactus" sorted by price should be shown
    When I refresh the plant list
    Then page 2 of the plants of "Cactus" sorted by price should be shown
    And the search and the category filter "Cactus" should be kept
    When I click Edit on the first plant and go back in the browser
    Then page 2 of the plants of "Cactus" sorted by price should be shown
    And the search and the category filter "Cactus" should be kept
    When I change page to "99" in the address
    Then page 2 of the plants of "Cactus" sorted by price should be shown
    When I change sortBy to "abc" in the address
    Then page 2 of the plants of "Cactus" sorted by name should be shown
    When I change page to "2abc" in the address
    Then page 1 of the plants of "Cactus" sorted by name should be shown

  @TC_UI_Plant_11
  Scenario: Quantity messages and quantity 0
    When I open the Add Plant page
    And I fill the plant form with name "Quantity", category "Cactus", price "5" and quantity "-1"
    And I save the plant form
    Then the plant Quantity should show the red message "Quantity cannot be negative"
    When I enter plant Quantity "2.5"
    And I save the plant form
    Then the plant Quantity should show the red message "Quantity must be a whole number"
    When I enter plant Quantity "0"
    And I save the plant form
    Then I should be back on the plant list with the message "Plant created successfully"
    And the saved plant should be listed with price "5.00" and quantity "0"

  @TC_UI_Plant_12
  Scenario: Admin can edit a plant, and an unknown ID shows Plant not found
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    When I open the Plant List page
    And I click Edit on plant "Rose"
    Then the plant Price field should contain "12.50"
    When I enter plant Price "20"
    And I save the plant form
    Then I should be back on the plant list with the message "Plant updated successfully"
    When I filter the plant list by sub-category "Cactus"
    Then the plant list should show "Rose" in "Cactus" under "Indoor" with price "20.00" and quantity "10"
    When I open the Edit Plant page for ID 999999
    Then the page should display "Plant not found"
    And the "Back to Plants" button should be displayed
    And the plant form should not be displayed
    When I click Back to Plants
    Then the Plant List page should be open

  @TC_UI_Plant_13
  Scenario: Cancel keeps the plant and Delete removes it
    Given a plant "Tulip" with price 5 and quantity 6 exists under "Cactus"
    When I open the Plant List page
    And I filter the plant list by sub-category "Cactus"
    And I click Delete on plant "Tulip"
    Then the dialog should ask to delete plant "Tulip" with the buttons "Cancel, Delete"
    When I cancel the dialog
    Then plant "Tulip" should be listed
    And plant "Tulip" should still exist via API
    When I click Delete on plant "Tulip"
    And I confirm the dialog
    Then the alert message "Plant deleted successfully" should be displayed
    And plant "Tulip" should no longer be listed

  @TC_UI_Plant_14
  Scenario: Plant with a sale cannot be deleted
    Given a plant "Rose" with price 12.5 and quantity 10 exists under "Cactus"
    And the Admin sells 1 of plant "Rose"
    When I open the Plant List page
    And I filter the plant list by sub-category "Cactus"
    And I click Delete on plant "Rose"
    And I confirm the dialog
    Then the alert message "Plant cannot be deleted because it has sales records." should be displayed
    And plant "Rose" should be listed
    And plant "Rose" should still exist via API

  @TC_UI_Plant_15
  Scenario: Cancel does not save, and a logged-out visitor goes to the login page
    When I open the Add Plant page
    And I fill the plant form with name "Cancelled", category "Cactus", price "5" and quantity "1"
    And I cancel the plant form
    Then the Plant List page should be open
    And the typed plant should not be saved
    When I log out of the Admin App
    And I navigate directly to "/admin/plants"
    Then I should be redirected to "/admin/login"
