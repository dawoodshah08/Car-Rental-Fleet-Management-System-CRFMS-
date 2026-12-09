@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    http://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.

@echo off
@setlocal

set ERROR_CODE=0

@REM Set title of command window
title %0

@REM ==== START VALIDATION ====
if not "%JAVA_HOME%" == "" goto OkJHome
for /f "delims=" %%i in ('where java 2^>nul') do set "JAVA_BIN=%%~dpi"
if defined JAVA_BIN (
  for %%i in ("%JAVA_BIN%..") do set "JAVA_HOME=%%~fi"
  goto OkJHome
)
echo Error: JAVA_HOME not found in your environment. >&2
goto error

:OkJHome
if exist "%JAVA_HOME%\bin\java.exe" goto init
echo Error: JAVA_HOME is set to an invalid directory: %JAVA_HOME% >&2
goto error

:init
set MAVEN_PROJECTBASEDIR=%MAVEN_BASEDIR%
if not "%MAVEN_PROJECTBASEDIR%"=="" goto endDetectBaseDir
set "MAVEN_PROJECTBASEDIR=%~dp0"
:endDetectBaseDir

if exist "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.properties" (
  for /F "usebackq tokens=1,2 delims==" %%A in ("%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.properties") do (
    if "%%A"=="distributionUrl" set DISTRIBUTION_URL=%%B
  )
)

set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
set "WRAPPER_DISTS=%MAVEN_USER_HOME%\wrapper\dists"
set "MAVEN_DIR=%WRAPPER_DISTS%\apache-maven-3.9.9"
set "MVN_CMD=%MAVEN_DIR%\apache-maven-3.9.9\bin\mvn.cmd"

if exist "%MVN_CMD%" goto runMaven

echo Downloading Apache Maven 3.9.9...
if not exist "%MAVEN_DIR%" mkdir "%MAVEN_DIR%"
powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%DISTRIBUTION_URL%' -OutFile '%MAVEN_DIR%\maven.zip'; Expand-Archive -Path '%MAVEN_DIR%\maven.zip' -DestinationPath '%MAVEN_DIR%' -Force; Remove-Item '%MAVEN_DIR%\maven.zip'"
if not exist "%MVN_CMD%" (
  echo Error: Failed to download Apache Maven. Ensure internet access or install Maven manually. >&2
  goto error
)

:runMaven
call "%MVN_CMD%" %*
set ERROR_CODE=%ERRORLEVEL%
goto end

:error
set ERROR_CODE=1

:end
@endlocal & exit /b %ERROR_CODE%
