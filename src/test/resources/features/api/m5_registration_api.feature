@api @m5
Feature: M5 Registration, Health and General Request Errors - API
  Automates the 15 API test cases from the M5 test case document (224095V, Group 14), based on SRS v2.2.
  Clients cannot be deleted in the app, so john_01, eve_01 and the other accounts get a unique username and email.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug IDs are those of the Group 14 final report:
  - BUG_M5_001: a Client registered through the API cannot log in (also tagged BUG_API_002 in M2)
  - BUG_M5_002: a full name of only non-breaking spaces is accepted
  - BUG_M5_003: a 100-character email with 65 characters before the @ is rejected
  - BUG_M5_004: a 100-character email with a 64-character domain name is rejected

  @TC_API_Registration_01 @known-bug @BUG_M5_001
  Scenario: Guest registers a Client account and can log in with it
    When I register via API with valid details
    Then the response status code should be 201
    And the response should have success true and message "Registration successful. Please log in."
    And the registered account should have role "CLIENT" and status "ACTIVE"
    And the response should not contain a token
    When I send a POST request to Client login with the newly registered credentials
    Then the response status code should be 200
    And the response should have success true and message "Login successful"
    And the response should contain a non-empty bearer token

  @TC_API_Registration_02
  Scenario: An extra role field cannot create an Admin
    When I register via API with the extra field "role" set to "ADMIN"
    Then the response status code should be 201
    And the registered account should have role "CLIENT" and status "ACTIVE"
    And the Admin login should reject the registered account

  @TC_API_Registration_03
  Scenario: An empty body returns the required message of all five fields
    When I register via API with an empty JSON object
    Then the response status code should be 400
    And the response should have success false and message "Validation failed"
    And the response should have exactly these field errors:
      | fullName        | Full name is required        |
      | email           | Email is required            |
      | username        | Username is required         |
      | password        | Password is required         |
      | confirmPassword | Please confirm your password |

  # The 100-character email uses 50 characters before the @. Longer parts are checked in cases 14 and 15.
  @TC_API_Registration_04
  Scenario: Email can have 100 characters but not 101
    When I register via API with a 101-character email
    Then the response status code should be 400
    And the response field error for "email" should be "Email must not exceed 100 characters"
    When I register via API with a 100-character email
    Then the response status code should be 201

  @TC_API_Registration_05
  Scenario: An email registered in a different case is rejected
    Given a Client "john" is registered
    When I register via API with the email of Client "john" in upper case
    Then the response status code should be 409
    And the response field error for "email" should be "Email is already registered"

  @TC_API_Registration_06
  Scenario: A username taken in a different case is rejected
    Given a Client "john" is registered
    When I register via API with the username of Client "john" in upper case
    Then the response status code should be 409
    And the response field error for "username" should be "Username is already taken"

  @TC_API_Registration_07
  Scenario: Usernames and emails of the Admin and inactive Clients stay reserved
    Given a Client "olduser" is registered
    And Client "olduser" has been deactivated
    When I register via API with username "admin"
    Then the response status code should be 409
    And the response field error for "username" should be "Username is already taken"
    And no account should have been created
    When I register via API with email "admin@qatraining.local"
    Then the response status code should be 409
    And the response field error for "email" should be "Email is already registered"
    And no account should have been created
    When I register via API with the username of Client "olduser"
    Then the response status code should be 409
    And the response field error for "username" should be "Username is already taken"
    And no account should have been created
    When I register via API with the email of Client "olduser"
    Then the response status code should be 409
    And the response field error for "email" should be "Email is already registered"
    And no account should have been created

  @TC_API_Registration_08
  Scenario: Password needs an uppercase letter, a lowercase letter and a number
    When I register via API with password "abcdefg1"
    Then the response status code should be 400
    And the response field error for "password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I register via API with password "ABCDEFG1"
    Then the response status code should be 400
    And the response field error for "password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I register via API with password "Abcdefgh"
    Then the response status code should be 400
    And the response field error for "password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @TC_API_Registration_09
  Scenario: Confirm password must be filled in and match
    When I register via API with confirmPassword ""
    Then the response status code should be 400
    And the response field error for "confirmPassword" should be "Please confirm your password"
    When I register via API with confirmPassword "Secret@124"
    Then the response status code should be 400
    And the response field error for "confirmPassword" should be "Passwords do not match"

  @TC_API_Registration_10
  Scenario: Health endpoint shows the application and database as UP without a token
    Given I have no authentication token
    When I send a GET request to "/api/health"
    Then the response status code should be 200
    And the response should have success true and message "Application is running"
    And the health data should show database "UP" and status "UP"

  @TC_API_Registration_11
  Scenario: Unsupported HTTP methods are rejected
    Given I have no authentication token
    When I send a DELETE request to "/api/client/public/auth/register"
    Then the response status code should be 405
    And the response should have success false and message "Method DELETE is not supported for this endpoint"
    When I send a PUT request to "/api/health"
    Then the response status code should be 405
    And the response should have success false and message "Method PUT is not supported for this endpoint"

  @TC_API_Registration_12
  Scenario: A text/plain body is rejected
    When I send the registration body "hello" as "text/plain"
    Then the response status code should be 415
    And the response should have success false and message "Content-Type must be application/json"

  @TC_API_Registration_13
  Scenario: Malformed JSON and an unknown URL use the common error format
    When I send the registration body "{\"fullName\": " as "application/json"
    Then the response status code should be 400
    And the response should use the common error format
    Given I am authenticated as an Admin via API
    When I send a GET request to "/api/does-not-exist"
    Then the response status code should be 404
    And the response should have success false and message "Resource not found"

  @TC_API_Registration_14 @known-bug @BUG_M5_003
  Scenario: A 100-character email with 65 characters before the @ is accepted
    When I register via API with an email of 65 characters before the @ and a 30-character domain name
    Then the response status code should be 201
    And the response should have success true and message "Registration successful. Please log in."

  @TC_API_Registration_15 @known-bug @BUG_M5_004
  Scenario: A 100-character email with a 64-character domain name is accepted
    When I register via API with an email of 31 characters before the @ and a 64-character domain name
    Then the response status code should be 201
    And the response should have success true and message "Registration successful. Please log in."

  # Extra check for a reported bug. It has no test case of its own (related: TC_UI_Registration_12, TC_API_Registration_03).
  @known-bug @BUG_M5_002
  Scenario: A full name of only spaces is rejected, also with non-breaking spaces
    When I register via API with a fullName of 3 normal spaces
    Then the response status code should be 400
    And the response field error for "fullName" should be "Full name is required"
    When I register via API with a fullName of 3 non-breaking spaces
    Then the response status code should be 400
    And the response field error for "fullName" should be "Full name is required"
    And no account should have been created
