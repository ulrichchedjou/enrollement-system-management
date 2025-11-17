@echo off
echo === Demarrage de SignUpManager en mode developpement ===
echo.

REM Charger les variables d'environnement depuis .env
if exist .env (
    echo Chargement des variables d'environnement depuis .env...
    for /f "tokens=1,2 delims==" %%a in (.env) do (
        set %%a=%%b
    )
    echo Variables chargees avec succes
) else (
    echo ERREUR: Fichier .env non trouve!
    echo Copiez .env.example vers .env et configurez les valeurs
    pause
    exit /b 1
)

echo.
echo Demarrage de l'application...
echo.

mvnw.cmd spring-boot:run

pause
