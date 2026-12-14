@echo off
set "JAVA_HOME=C:\Users\nasri\.jdks\jdk-25.0.5+8"
cd /d "C:\Users\nasri\Desktop\mod deplemet project"
call gradlew.bat build --console=plain > "C:\Users\nasri\Desktop\mod deplemet project\build_all.log" 2>&1
echo BUILD_EXIT=%ERRORLEVEL% >> "C:\Users\nasri\Desktop\mod deplemet project\build_all.log"
