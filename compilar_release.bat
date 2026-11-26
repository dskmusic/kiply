@echo off
setlocal
cd /d "%~dp0"
title Compilar Kiply (release)

echo.
echo === Compilando Kiply (release) ===
if "%KEYSTORE_FILE%"=="" (
    echo [AVISO] No hay variables KEYSTORE_FILE / KEYSTORE_PASSWORD / KEY_ALIAS / KEY_PASSWORD.
    echo         Se firmara con la clave de DEPURACION: sirve para probar, no para publicar.
) else (
    echo Firmando con el keystore: %KEYSTORE_FILE%
)
echo.
call gradlew.bat assembleRelease
if errorlevel 1 (
    echo.
    echo [ERROR] La compilacion ha fallado. Revisa el mensaje de arriba.
    pause
    exit /b 1
)
echo.
echo APK listo en:
echo   %~dp0app\build\outputs\apk\release\app-release.apk
echo.
pause
exit /b 0
