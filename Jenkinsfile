pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    // Checks GitHub every 5 minutes and runs when the job's branch (main) has new commits.
    // Jenkins reads this on the first build, so start that one by hand.
    triggers {
        pollSCM('H/5 * * * *')
    }

    parameters {
        string(name: 'BASE_URL', defaultValue: 'http://localhost:8080', description: 'QA Training App base URL')
        string(name: 'TAGS', defaultValue: 'not @known-bug', description: 'Cucumber tag expression for the regression gate')
        booleanParam(name: 'HEADLESS', defaultValue: true, description: 'Run Chrome in headless mode')
        booleanParam(name: 'RUN_KNOWN_BUGS', defaultValue: true, description: 'Run @known-bug scenarios as a non-blocking stage')
        choice(name: 'MODULE', choices: ['all', 'm1', 'm2', 'm3', 'm4', 'm5', 'm6'], description: 'Run every module, or only one (m5 = Registration, Health and Request Errors)')
    }

    // Optional: uncomment if JDK/Maven are configured under Manage Jenkins -> Tools
    // tools {
    //     jdk 'JDK21'
    //     maven 'Maven3'
    // }

    stages {
        stage('Environment Check') {
            steps {
                script {
                    runCmd('java -version')
                    runCmd('mvn -version')
                    runCmd('mvn -B -q clean') // so reports of an earlier build are never archived again
                }
            }
        }

        stage('Verify App Health') {
            steps {
                script {
                    def healthUrl = "${params.BASE_URL}/api/health"
                    if (isUnix()) {
                        sh "curl -sf '${healthUrl}'"
                    } else {
                        bat "curl.exe -sf \"${healthUrl}\""
                    }
                }
            }
        }

        stage('Regression Tests (API + UI)') {
            steps {
                // A failed test fails the build, but the known-bug stage still runs and saves its report.
                catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
                    script {
                        try {
                            runTests(params.TAGS)
                        } finally {
                            copyReports('regression', true)
                        }
                    }
                }
            }
        }

        stage('Known Bugs Check (Non-Blocking)') {
            when {
                expression { return params.RUN_KNOWN_BUGS }
            }
            steps {
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    script {
                        try {
                            runTests('@known-bug')
                        } finally {
                            copyReports('known-bugs', false)
                        }
                    }
                }
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/cucumber-reports/*-report.*,target/surefire-regression/*.xml', allowEmptyArchive: true
            junit allowEmptyResults: true, testResults: 'target/surefire-regression/*.xml'
        }
    }
}

def runTests(String tags) {
    // MODULE limits the run to one module, for example "@m5 and (not @known-bug)". "all" changes nothing.
    if (params.MODULE && params.MODULE != 'all') {
        tags = "@${params.MODULE} and (${tags})"
    }
    // Set QA_DB_URL in Jenkins (Manage Jenkins -> System) if the app does not use the database in config.properties.
    def dbUrl = env.QA_DB_URL ? " \"-Ddb.url=${env.QA_DB_URL}\"" : ''
    runCmd("mvn -B test \"-Dcucumber.filter.tags=${tags}\" \"-Dheadless=${params.HEADLESS}\" \"-Dbase.url=${params.BASE_URL}\"${dbUrl}")
}

def runCmd(String command) {
    if (isUnix()) {
        sh command
    } else {
        bat command
    }
}

def copyReports(String prefix, boolean copySurefire) {
    if (isUnix()) {
        sh """
            if [ -f target/cucumber-reports/report.html ]; then cp target/cucumber-reports/report.html target/cucumber-reports/${prefix}-report.html; fi
            if [ -f target/cucumber-reports/report.json ]; then cp target/cucumber-reports/report.json target/cucumber-reports/${prefix}-report.json; fi
            if [ "${copySurefire}" = "true" ] && [ -d target/surefire-reports ]; then
                mkdir -p target/surefire-regression
                cp target/surefire-reports/*.xml target/surefire-regression/ 2>/dev/null || true
            fi
        """
    } else {
        bat """
            if exist target\\cucumber-reports\\report.html copy /Y target\\cucumber-reports\\report.html target\\cucumber-reports\\${prefix}-report.html
            if exist target\\cucumber-reports\\report.json copy /Y target\\cucumber-reports\\report.json target\\cucumber-reports\\${prefix}-report.json
            if "${copySurefire}"=="true" if exist target\\surefire-reports\\*.xml (
                if not exist target\\surefire-regression mkdir target\\surefire-regression
                copy /Y target\\surefire-reports\\*.xml target\\surefire-regression\\
            )
        """
    }
}
