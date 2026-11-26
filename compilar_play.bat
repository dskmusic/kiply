@echo off
setlocal
cd /d "%~dp0"
title Compilar Kiply para Google Play (AAB)
rem Genera el paquete .aab de la variante "play" (sin acceso a todos los archivos). No cambia nada de las demas compilaciones.
rem Pide el keystore de subida: no se guarda en ningun archivo.
echo.
echo === Kiply para Google Play ===
echo.
set /p KS="Ruta del keystore (.jks) [Enter = firmar con la clave de depuracion, solo pruebas]: "
if not "%KS%"=="" (
  set KEYSTORE_FILE=%KS%
  set /p KEYSTORE_PASSWORD="Contrasena del keystore: "
  set /p KEY_ALIAS="Alias de la clave [kiply]: "
  if "%KEY_ALIAS%"=="" set KEY_ALIAS=kiply
  set /p KEY_PASSWORD="Contrasena de la clave: "
)
call gradlew.bat bundlePlay
if errorlevel 1 (
  echo.
  echo [ERROR] La compilacion ha fallado. Revisa el mensaje de arriba.
  pause
  exit /b 1
)
echo.
echo Listo. El paquete esta en: app\build\outputs\bundle\play\
echo Subelo en Play Console (Produccion o Pruebas internas).
pause
exit /b 0
