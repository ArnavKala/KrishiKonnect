@echo off
cd /d "%~dp0\..\backend"
if exist ".\mvnw.cmd" (
    call .\mvnw.cmd spring-boot:run
) else (
    mvn spring-boot:run
)
