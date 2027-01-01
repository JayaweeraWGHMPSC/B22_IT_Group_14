@api @m1
Feature: M1 Dashboard and User Management - API Automation
  Automates the 15 API test cases from TestCaseDocument_M1_224121B (Group 14).
  Clients cannot be deleted in the app, so tests register new unique Clients and compare
  dashboard counts before and after, instead of needing an empty database.

  @TC_API_Dashboard_01
  Scenario: Dashboard summary counts match the Admin list endpoints
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "dashMain"
    And a sub-category exists via API with key "dashSub" under "dashMain"
    And a plant "dashPlant" with price 12.50 and quantity 10 exists under "dashSub"
    And the Admin sells 1 of plant "dashPlant"
    When I request the dashboard summary
    Then the response status code should be 200
    And the response should have success true and message "Dashboard summary retrieved successfully"
    And every dashboard count should match its Admin list endpoint

  @TC_API_Dashboard_02
  Scenario: Low stock counts plants with quantity 0 and 4 but not 5
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "lowMain"
    And a sub-category exists via API with key "lowSub" under "lowMain"
    And I note the current dashboard summary
    And a plant "qty0" with price 5.00 and quantity 0 exists under "lowSub"
    And a plant "qty4" with price 5.00 and quantity 4 exists under "lowSub"
    And a plant "qty5" with price 5.00 and quantity 5 exists under "lowSub"
    When I request the dashboard summary
    Then total plants should increase by 3 and low stock should increase by 2

  @TC_API_Dashboard_03
  Scenario: Sales total and revenue include Admin sales and Client purchases
    Given I am authenticated as an Admin via API
    And a main category exists via API with key "revMain"
    And a sub-category exists via API with key "revSub" under "revMain"
    And a plant "rose" with price 12.50 and quantity 50 exists under "revSub"
    And a plant "fern" with price 8.00 and quantity 50 exists under "revSub"
    And I note the current dashboard summary
    And the Admin sells 3 of plant "rose"
    And the default Client buys 2 of plant "fern"
    When I request the dashboard summary
    Then total sales should increase by 2 and revenue should increase by "53.50"

  @TC_API_Dashboard_04
  Scenario: Dashboard summary is rejected without a token
    Given I have no authentication token
    When I request the dashboard summary
    Then the response status code should be 401
    And the response should have success false and message "Authentication required"

  @TC_API_Dashboard_05
  Scenario: Dashboard summary is rejected for a Client token
    Given I am authenticated as a Client via API
    When I request the dashboard summary
    Then the response status code should be 403
    And the response should have success false and message "You do not have permission to access this resource"

  @TC_API_Dashboard_06
  Scenario: User list shows 10 Clients per page with the newest first by default
    Given I am authenticated as an Admin via API
    And at least 11 Clients exist
    When I request the user list
    Then the response status code should be 200
    And the response should have success true and message "Users retrieved successfully"
    And the user list should have 10 Clients sorted by newest registration
    And every listed user should have complete details with a UTC registration time
    And the user list should not contain an Admin account

  @TC_API_Dashboard_07
  Scenario: User search is partial and not case-sensitive for username and email
    Given I am authenticated as an Admin via API
    And a Client "john" is registered
    When I request the user list with search "USER"
    Then the user list should contain the default Client
    When I request the user list with search "EXAMPLE"
    Then the user list should contain Client "john"
    And every listed user should contain "EXAMPLE" in the username or email
    When I request the user list with search "nomatch99"
    Then the response status code should be 200
    And the user list should be empty

  @TC_API_Dashboard_08
  Scenario: Status filter returns the correct users for ALL, ACTIVE and INACTIVE
    Given I am authenticated as an Admin via API
    And a Client "activeA" is registered
    And a Client "activeB" is registered
    And a Client "inactiveC" is registered
    And Client "inactiveC" has been deactivated
    When I request the user list
    Then the user list should contain Client "activeA"
    And the user list should contain Client "inactiveC"
    When I request the user list with status "ACTIVE"
    Then every listed user should have status "ACTIVE"
    And the user list should contain Client "activeA"
    And the user list should contain Client "activeB"
    When I request the user list with status "INACTIVE"
    Then every listed user should have status "INACTIVE"
    And the user list should contain Client "inactiveC"

  @TC_API_Dashboard_09
  Scenario: Admin can deactivate an active Client
    Given I am authenticated as an Admin via API
    And a Client "john" is registered
    When I deactivate Client "john" via API
    Then the response status code should be 200
    And the response should have success true and message "User deactivated successfully."
    And Client "john" should have status "INACTIVE" in the user list

  @TC_API_Dashboard_10
  Scenario: Deactivating an inactive Client is rejected
    Given I am authenticated as an Admin via API
    And a Client "john" is registered
    And Client "john" has been deactivated
    When I deactivate Client "john" via API
    Then the response status code should be 409
    And the response should have success false and message "User is already inactive"
    And Client "john" should have status "INACTIVE" in the user list

  # TC 11 and 12 use the default Client, because new Clients cannot log in (BUG_API_002).
  @TC_API_Dashboard_11
  Scenario: An existing Client token stops working when the Client is deactivated
    Given I am authenticated as an Admin via API
    And the default Client is logged in with a saved token
    When I deactivate the default Client via API
    Then the response status code should be 200
    When I request My Purchases with the saved token
    Then the response status code should be 401
    And the response should have success false and message "Your account is inactive. Please contact support."

  @TC_API_Dashboard_12
  Scenario: A reactivated Client must log in again because old tokens stay invalid
    Given I am authenticated as an Admin via API
    And the default Client is logged in with a saved token
    And I deactivate the default Client via API
    When I activate the default Client via API
    Then the response status code should be 200
    And the response should have success true and message "User activated successfully."
    When I request My Purchases with the saved token
    Then the response status code should be 401
    When the default Client logs in again and requests My Purchases
    Then the response status code should be 200

  @TC_API_Dashboard_13
  Scenario: Activating an active Client is rejected
    Given I am authenticated as an Admin via API
    When I activate the default Client via API
    Then the response status code should be 409
    And the response should have success false and message "User is already active"

  @TC_API_Dashboard_14
  Scenario: Admin accounts and unknown IDs return User not found
    Given I am authenticated as an Admin via API
    When I try to deactivate the Admin account via API
    Then the response status code should be 404
    And the response should have success false and message "User not found"
    When I try to activate user ID 999999 via API
    Then the response status code should be 404
    And the response should have success false and message "User not found"
    And the Admin account can still log in

  # The bug depends on timing, so the 6 parallel requests are repeated for several rounds.
  @TC_API_Dashboard_15 @known-bug @BUG_M1_004
  Scenario: Only one of 6 deactivate requests sent at the same time succeeds
    Given I am authenticated as an Admin via API
    And a Client "john" is registered
    When I send 6 deactivate requests at the same time for Client "john" in 10 rounds
    Then each round should have exactly 1 success and the rest "User is already inactive"
    And Client "john" should have status "INACTIVE" in the user list
