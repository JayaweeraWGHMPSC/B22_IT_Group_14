@echo off
rem Short commands for the M3 Plant tests. The app must already be running.
rem Usage: .\run-m3 api | ui | pass | all | TC_UI_Plant_05 | BUG_M3_004
rem Add the word slow to watch the UI steps one by one: .\run-m3 BUG_M3_004 slow
setlocal
cd /d "%~dp0"
set "TAGS="
if "%~1"=="" goto usage
if /i "%~1"=="api"  set "TAGS=@m3 and @api"
if /i "%~1"=="ui"   set "TAGS=@m3 and @ui"
if /i "%~1"=="pass" set "TAGS=@m3 and not @known-bug"
if /i "%~1"=="all"  set "TAGS=@m3"
if not defined TAGS set "TAGS=@m3 and @%~1"
set "SLOW=0"
if /i "%~2"=="slow" set "SLOW=3000"
echo Running: %TAGS%
call mvn test "-Dcucumber.filter.tags=%TAGS%" "-Dslow=%SLOW%"
exit /b %ERRORLEVEL%

:usage
echo Usage: .\run-m3 api ^| ui ^| pass ^| all ^| TC_UI_Plant_05 ^| BUG_M3_004  [slow]
exit /b 1
