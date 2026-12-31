# QA Training App — Test Automation (IS4600 Group 14)

Shared **Cucumber + Selenium + Rest Assured** Maven project for IS4600 Task 4.

Currently includes **Module 2 — Category Management (224103X)**:
- **15 API test cases** (`src/test/resources/features/api/m2_category_api.feature`)
- **15 UI test cases** (`src/test/resources/features/ui/m2_category_ui.feature`) + 1 dedicated branding defect scenario (`@BUG_M2_002`)

## Prerequisites
- **Java 21** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **Google Chrome** (Selenium 4 Selenium Manager resolves ChromeDriver automatically)
- **MySQL 8.x** and `qa-training-app.jar` running on `http://localhost:8080`

Start the app from its folder so `application.yml` is loaded:
```powershell
java -jar qa-training-app.jar
```
Verify: `http://localhost:8080/api/health`

## Running Tests
```powershell
# Run all tests (including @known-bug scenarios)
mvn test

# Run only clean regression tests (exclude reported Task 3 bugs)
# Note: in Windows PowerShell, quote the entire -D flag!
mvn test "-Dcucumber.filter.tags=not @known-bug"

# Run only Module 2 API tests
mvn test "-Dcucumber.filter.tags=@api and @m2"

# Run only Module 2 UI tests in headless Chrome
mvn test "-Dcucumber.filter.tags=@ui and @m2" "-Dheadless=true"

# Run a single test case or bug check
mvn test "-Dcucumber.filter.tags=@TC_API_Category_Create_001"
mvn test "-Dcucumber.filter.tags=@BUG_M2_001"
```

HTML & JSON reports are generated under `target/cucumber-reports/`.

## Known-Bug Tag Convention
Per Week 9–10 automation guidelines, failing tests linked to Task 3 reported bugs are **not** disabled and their assertions are **not** inverted. They assert the SRS expected result and are tagged `@known-bug @BUG_...`:
- `@BUG_M2_001` — Reset button leaves text in "Search by name" input (`TC_UI_Category_NoData_001`)
- `@BUG_M2_002` — Admin top bar typo `"QA Traning App · Admin"` (dedicated branding scenario)
- `@BUG_API_001` — `POST /api/admin/plants` accepts `price = 0` (`TC_API_Plant_Create_001`)
- `@BUG_API_002` — Newly registered Client login returns `404` (`TC_API_Auth_Client_Login_001`)
- `@BUG_API_003` — `POST /api/client/purchases` does not reduce plant stock (`TC_API_Client_Purchase_001`)

## Team Git Workflow
1. Clone your group's GitHub repo and copy this project structure into it (or push this as the initial commit on `main`).
2. Each member creates a branch for their module: `git checkout -b feat/mX-<module>-automation`.
3. Add new feature files under `src/test/resources/features/{api,ui}/`, Page Objects under `src/test/java/pages/`, and step definitions under `src/test/java/stepdefs/{api,ui}/`.
4. Open a PR to `main` after verifying `mvn test -Dcucumber.filter.tags="not @known-bug"`.

## First-Run Swagger Check
Double-check these response JSON field names against `http://localhost:8080/v3/api-docs/1-admin` on your first live run:
- `GET /api/admin/categories` total count (`data.totalElements`, `data.total`, or `data.totalItems`) and list path (`data.content` in cleanup)
- `POST /api/admin/categories` parent field (`data.parentId` / `data.parentName`)
- Any UI locator if the live DOM uses different attributes (Page Objects already use flexible label/name/placeholder selectors)
