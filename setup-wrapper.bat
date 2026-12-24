@echo off
REM Downloads the Gradle wrapper jar (binary file, tai GitHub repo-te push kora jayni).
REM Android Studio-te open korar age ekbar ei file-ta double-click kore run koro.
if exist "gradle\wrapper\gradle-wrapper.jar" (
    echo Gradle wrapper jar already ache.
    pause
    exit /b 0
)
echo Gradle wrapper jar download hocche...
powershell -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar' -OutFile 'gradle\wrapper\gradle-wrapper.jar'"
if exist "gradle\wrapper\gradle-wrapper.jar" (
    echo Done. Ekhon Android Studio-te project open koro.
) else (
    echo Download failed. Internet connection check kore abar try koro.
)
pause
