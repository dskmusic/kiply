@echo off
setlocal
cd /d "%~dp0"
title Subir cambios de Kiply a GitHub

rem GitHub solo recibe cambios desde este PC: un push normal siempre funciona (no hace falta bajar nada).

git rev-parse --is-inside-work-tree >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Esta carpeta no es un repositorio Git.
    goto :error
)

echo.
echo === Cambios pendientes ===
git status --short
echo.

rem Seguridad: nunca debe ir al repositorio ninguno de estos archivos.
for %%F in (local.properties) do (
    git ls-files --error-unmatch %%F >nul 2>&1
    if not errorlevel 1 (
        echo [ERROR] %%F esta en el repositorio. Quitalo con: git rm --cached %%F
        goto :error
    )
)

for %%E in (jks keystore p12) do (
    for /f %%G in ('git ls-files "*.%%E"') do (
        echo [ERROR] El keystore %%G esta en el repositorio. Quitalo con: git rm --cached %%G
        goto :error
    )
)

set /p commitMsg="Mensaje del commit (Enter = fecha y hora): "
if "%commitMsg%"=="" set commitMsg=Actualizacion %date% %time%

git add -A
git diff --cached --quiet
if not errorlevel 1 (
    echo.
    echo No hay nada nuevo que subir.
    goto :actions
)

git commit -m "%commitMsg%"
if errorlevel 1 (
    echo [ERROR] El commit ha fallado.
    goto :error
)

echo.
echo Subiendo a GitHub...
git push -u origin HEAD
if errorlevel 1 (
    echo.
    echo [ERROR] El push ha fallado. Suele ser la conexion o la sesion de GitHub.
    echo Prueba: gh auth status   ^(y si hace falta: gh auth login^)
    echo Vuelve a lanzar este script: no se pierde nada y NO se fuerza el push.
    goto :error
)
echo.
echo Subido correctamente.

:actions
echo.
echo Para publicar una version: Actions ^> Build release APK ^> Run workflow
echo ^(la version por defecto sale de version.properties^).
set /p runAction="Abrir GitHub Actions ahora? (S/N): "
if /i "%runAction%"=="S" start "" "https://github.com/dskmusic/kiply/actions/workflows/build-release.yml"
exit /b 0

:error
echo.
pause
exit /b 1
