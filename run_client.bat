@echo off
set "JAVA_HOME=C:\Users\nasri\.jdks\jdk-25.0.5+8"
cd /d "C:\Users\nasri\Desktop\mod deplemet project"
call gradlew.bat runClient --console=plain > "C:\Users\nasri\Desktop\mod deplemet project\run_client.log" 2>&1
echo CLIENT_EXIT=%ERRORLEVEL% >> "C:\Users\nasri\Desktop\mod deplemet project\run_client.log"
