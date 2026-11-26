@echo off
setlocal
cd /d "%~dp0"
title Compilar Kiply (debug)

echo.
echo === Compilando Kiply (debug) ===
echo Usa las claves de local.properties si existe ^(compilacion local^).
echo.
call gradlew.bat assembleDebug
if errorlevel 1 (
    echo.
    echo [ERROR] La compilacion ha fallado. Revisa el mensaje de arriba.
    pause
    exit /b 1
)
echo.
echo APK listo en:
echo   %~dp0app\build\outputs\apk\debug\app-debug.apk
echo ^(se instala a la vez que la release: lleva el sufijo .debug^).
echo.
pause
exit /b 0
