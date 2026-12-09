@echo off
rem Builds the mod. Needs JDK 25 and internet access (Gradle downloads Minecraft + Fabric).
rem The finished jar is build\libs\chess-pvp-VERSION.jar (not the -sources one).
cd /d "%~dp0"
java -version
call gradlew.bat build
echo.
echo Done. Put the jar from build\libs\ (without -sources) into your mods folder.
pause
