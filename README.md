# QA Training App — Test Automation (IS4600 Group 14)

Shared **Cucumber + Selenium + Rest Assured** Maven test automation project for the IS4600 Group Assignment (Task 4), covering both API and UI tests across all assigned modules.

## Prerequisites
- **Java 21** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **Git** (`git --version`)
- **Google Chrome** (Selenium 4 Selenium Manager resolves ChromeDriver automatically)
- **MySQL 8.x** and `qa-training-app.jar` running locally on `http://localhost:8080`

Start the application from the folder containing `qa-training-app.jar` and `application.yml`:
```powershell
java -jar qa-training-app.jar
```
Verify:
- Health check: `http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Admin App: `http://localhost:8080/admin`
- Client App: `http://localhost:8080/client`

## Project Structure
```text
src/test/
  java/
    api/          # Shared Rest Assured client helpers (ApiClient.java)
    config/       # Configuration reader (ConfigReader.java)
    hooks/        # Cucumber @Before/@After hooks (browser lifecycle, screenshots, cleanup)
    pages/        # Selenium Page Objects (extend BasePage)
    runners/      # Cucumber JUnit 5 suite runner (TestRunner.java)
    stepdefs/
      api/        # API step definitions per module
      ui/         # UI step definitions per module
    support/      # DriverFactory and per-scenario TestContext
  resources/
    config.properties
    junit-platform.properties
    features/
      api/        # API Gherkin feature files (mX_<module>_api.feature)
      ui/         # UI Gherkin feature files (mX_<module>_ui.feature)
```

## Running Tests
> **Windows PowerShell note:** wrap the entire `-D...` argument in double quotes.

```powershell
# Run all tests (including @known-bug scenarios)
mvn test

# Run only clean regression tests (exclude reported Task 3 bugs)
mvn test "-Dcucumber.filter.tags=not @known-bug"

# Run only known-bug verification scenarios
mvn test "-Dcucumber.filter.tags=@known-bug"

# Run a single module (replace @mX with @m1 .. @m6)
mvn test "-Dcucumber.filter.tags=@mX and not @known-bug"

# Run API tests only / UI tests only (headless Chrome)
mvn test "-Dcucumber.filter.tags=@api"
mvn test "-Dcucumber.filter.tags=@ui" "-Dheadless=true"

# Run a single test case or bug check
mvn test "-Dcucumber.filter.tags=@TC_<TEST_ID>"
mvn test "-Dcucumber.filter.tags=@BUG_<BUG_ID>"
```

HTML and JSON reports are generated under `target/cucumber-reports/`. Failed UI scenarios automatically embed screenshots in `target/cucumber-reports/report.html`.

### Allure report
```powershell
# "clean" removes the results of earlier runs
mvn clean test "-Dcucumber.filter.tags=@api or @ui" "-Dheadless=true"

# Run this also when tests failed. The first time, it downloads Allure.
mvn allure:report
```
Open `target/allure-report/index.html` in a browser. Tests tagged `@known-bug` are shown as failed.

## Tagging & Known-Bug Convention
Tag every scenario with:
- Layer: `@api` or `@ui`
- Module: `@m1` … `@m6`
- Test Case ID: `@TC_...`
- Known Task 3 defects: `@known-bug @BUG_...`

Per the course test automation guidelines, tests linked to bugs already reported in Task 3 are **not** disabled and their assertions are **not** inverted. They assert the SRS expected result and carry `@known-bug @BUG_...` so the team can distinguish known bugs from new regressions.

## Team Git Workflow
1. Clone the repository:
   ```powershell
   git clone https://github.com/JayaweeraWGHMPSC/B22_IT_Group_14.git
   cd B22_IT_Group_14
   ```
2. Create a branch for your module (never push directly to `main`):
   ```powershell
   git checkout -b feat/mX-<module>
   ```
3. Add your module files:
   - Feature files under `src/test/resources/features/{api,ui}/`
   - Step definitions under `src/test/java/stepdefs/{api,ui}/`
   - New Page Objects under `src/test/java/pages/`
   - New API helper methods inside the shared `src/test/java/api/ApiClient.java`
4. Reuse shared step definitions and helpers to avoid `DuplicateStepDefinitionException`.
5. Verify your module locally with `qa-training-app.jar` running:
   ```powershell
   mvn test "-Dcucumber.filter.tags=@mX and not @known-bug"
   ```
6. Open a Pull Request to `main`. Do **not** commit `qa-training-app.jar`, `application.yml`, `target/`, or assignment documents.

## API & Config Overrides
Default settings live in `src/test/resources/config.properties` and can be overridden at runtime:
```powershell
mvn test "-Dbase.url=http://localhost:8080" "-Dheadless=true"
```
Refer to `http://localhost:8080/v3/api-docs/0-all` for exact endpoint paths and request/response schemas when implementing new modules.

## CI/CD (Jenkins)
A ready-to-use `Jenkinsfile` is included at the repository root. It checks `BASE_URL/api/health`, runs the regression gate (`not @known-bug`) in headless Chrome, runs `@known-bug` scenarios in a non-blocking stage, and archives both Cucumber HTML/JSON reports under `target/cucumber-reports/`.

Because the QA Training App defaults to port `8080`, run Jenkins on a separate port (for example `8081`).

**Run on every merge to `main`:** create a Pipeline job with *Pipeline script from SCM*, this repository and the branch `*/main`, then start the first build by hand. After that, Jenkins checks GitHub every 5 minutes and runs when `main` has new commits. The app and MySQL must be running. If the app uses a different database from `config.properties`, set the global environment variable `QA_DB_URL` in Jenkins.

**Run one module:** use **Build with Parameters** and set `MODULE`, for example `m5` for Registration, Health and Request Errors. It applies to the regression stage and the known-bug stage. The default `all` runs every module.

