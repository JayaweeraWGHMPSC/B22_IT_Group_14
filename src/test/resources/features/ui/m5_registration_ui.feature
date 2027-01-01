@ui @m5
Feature: M5 Registration - UI
  Automates the 15 UI test cases from the M5 test case document (224095V, Group 14), based on SRS v2.2.
  Clients cannot be deleted in the app, so john_01, ann_01 and the other accounts get a unique username and email.
  Scenarios tagged @known-bug check the SRS expected result, so they fail until the app is fixed.
  The bug ID is that of the Group 14 final report:
  - BUG_M5_005: each emoji in Full Name counts as 2 characters

  @TC_UI_Registration_01
  Scenario: Registration page shows the header, title, mandatory fields, hints and login link
    When I open the registration page
    Then the Client header should be green with the logo and "QA Training App"
    And the Client header links should be "Plants, Login, Register"
    And the registration page should show the logo, "QA Training App" and the title "Create an account"
    And the fields "Full Name, Email, Username, Password, Confirm Password" should be marked as mandatory
    And the hint "4 to 20 characters: letters, numbers and underscores." should be below "Username"
    And the hint "8 to 20 characters, with an uppercase letter, a lowercase letter and a number." should be below "Password"
    And the registration page should have a "Register" button and the link "Already have an account? Log in"

  @TC_UI_Registration_02
  Scenario: Guest registers and is sent to the login page without being logged in
    When I submit the registration form with valid data
    Then I should be redirected to "/client/login"
    And the alert message "Registration successful. Please log in." should be displayed
    And the message should be above the login form
    And the Client header links should be "Plants, Login, Register"

  @TC_UI_Registration_03
  Scenario: Empty form shows the required message below all five fields
    When I submit the empty registration form
    Then the registration form should show only these messages in red:
      | Full Name        | Full name is required        |
      | Email            | Email is required            |
      | Username         | Username is required         |
      | Password         | Password is required         |
      | Confirm Password | Please confirm your password |

  @TC_UI_Registration_04
  Scenario: Full Name needs 2 to 50 characters
    When I submit the registration form with "Full Name" set to "A"
    Then the message below "Full Name" should be "Full name must be between 2 and 50 characters"
    When I submit the registration form with a 51-character "Full Name"
    Then the message below "Full Name" should be "Full name must be between 2 and 50 characters"
    When I submit the registration form with "Full Name" set to "Al"
    Then the registration should succeed

  @TC_UI_Registration_05
  Scenario: Email with a wrong format, 101 characters or an existing address is rejected
    Given a Client "john" is registered
    When I submit the registration form with "Email" set to "john@domain"
    Then the message below "Email" should be "Please enter a valid email address"
    When I submit the registration form with a 101-character "Email"
    Then the message below "Email" should be "Email must not exceed 100 characters"
    When I submit the registration form with the email of Client "john" in upper case
    Then the message below "Email" should be "Email is already registered"

  # "abcd" would already be taken on the second run, so a unique 4-character username is used.
  @TC_UI_Registration_06
  Scenario: Username needs 4 to 20 letters, numbers and underscores
    When I submit the registration form with "Username" set to "abc"
    Then the message below "Username" should be "Username must be between 4 and 20 characters"
    When I submit the registration form with a 21-character "Username"
    Then the message below "Username" should be "Username must be between 4 and 20 characters"
    When I submit the registration form with "Username" set to "john-01"
    Then the message below "Username" should be "Username can only contain letters, numbers and underscores"
    When I submit the registration form with a 4-character "Username"
    Then the registration should succeed

  @TC_UI_Registration_07
  Scenario: A username taken in a different case is rejected
    Given a Client "john" is registered
    When I submit the registration form with the username of Client "john" in upper case
    Then the message below "Username" should be "Username is already taken"

  @TC_UI_Registration_08
  Scenario: Usernames and emails of the Admin and inactive Clients stay reserved
    Given a Client "olduser" is registered
    And Client "olduser" has been deactivated
    When I submit the registration form with "Username" set to "admin"
    Then the message below "Username" should be "Username is already taken"
    When I submit the registration form with the username of Client "olduser"
    Then the message below "Username" should be "Username is already taken"
    When I submit the registration form with "Email" set to "admin@qatraining.local"
    Then the message below "Email" should be "Email is already registered"
    When I submit the registration form with the email of Client "olduser"
    Then the message below "Email" should be "Email is already registered"

  @TC_UI_Registration_09
  Scenario: Password length and complexity messages
    When I submit the registration form with "Password" set to "Abcde1x"
    Then the message below "Password" should be "Password must be between 8 and 20 characters"
    When I submit the registration form with a 21-character "Password"
    Then the message below "Password" should be "Password must be between 8 and 20 characters"
    When I submit the registration form with "Password" set to "abcdefg1"
    Then the message below "Password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I submit the registration form with "Password" set to "ABCDEFG1"
    Then the message below "Password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"
    When I submit the registration form with "Password" set to "Abcdefgh"
    Then the message below "Password" should be "Password must contain at least one uppercase letter, one lowercase letter and one number"

  @TC_UI_Registration_10
  Scenario: Confirm Password must match and must not be empty
    When I submit the registration form with "Confirm Password" set to "Secret@124"
    Then the message below "Confirm Password" should be "Passwords do not match"
    When I submit the registration form with "Confirm Password" set to ""
    Then the message below "Confirm Password" should be "Please confirm your password"

  @TC_UI_Registration_11
  Scenario: Password fields mask their input
    When I open the registration page
    Then typing "Secret@123" into "Password" should show masked characters
    And typing "Secret@123" into "Confirm Password" should show masked characters

  @TC_UI_Registration_12
  Scenario: Spaces around Full Name, Email and Username are trimmed
    When I submit the registration form with spaces around Full Name, Email and Username
    Then the registration should succeed
    And the account should be saved without the spaces
    When I log in with the registered account
    Then I should be redirected to "/client/plants"

  @TC_UI_Registration_13
  Scenario: A logged-in Client is sent from the registration page to the Plant Catalog
    Given I am logged in to the Client App
    When I navigate directly to "/client/register"
    Then I should be redirected to "/client/plants"

  @TC_UI_Registration_14
  Scenario: Only the first failing rule of each field is shown
    When I submit the registration form with a 101-character email without an @ and:
      | Full Name        |     |
      | Username         | ab- |
      | Password         | abc |
      | Confirm Password | xyz |
    Then the registration form should show only these messages in red:
      | Full Name        | Full name is required                        |
      | Email            | Email must not exceed 100 characters         |
      | Username         | Username must be between 4 and 20 characters |
      | Password         | Password must be between 8 and 20 characters |
      | Confirm Password | Passwords do not match                       |
    And no registration request should have been sent
    And no account should exist for the submitted data

  @TC_UI_Registration_15
  Scenario: A new Client appears as Active in the Admin users list
    When I submit the registration form with valid data
    Then the registration should succeed
    When I am logged in to the Admin App
    And I search for the registered account on the Users page
    Then the registered account should be listed with its details, a "green" "Active" badge and today's date

  # Extra checks for a reported bug. It has no test case of its own (related: TC_UI_Registration_04).
  # There are two scenarios, so that one failure does not hide the other.
  @known-bug @BUG_M5_005
  Scenario: A Full Name of 30 emoji is accepted
    When I submit the registration form with a Full Name of 30 emoji
    Then the registration should succeed

  @known-bug @BUG_M5_005
  Scenario: A Full Name of 1 emoji is rejected
    When I submit the registration form with a Full Name of 1 emoji
    Then the message below "Full Name" should be "Full name must be between 2 and 50 characters"
    And no account should exist for the submitted data
