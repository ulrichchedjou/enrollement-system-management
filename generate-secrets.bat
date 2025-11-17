@echo off
REM Script de génération de secrets sécurisés pour Windows

echo === Generation des secrets pour SignUpManager ===
echo.

REM Générer JWT Secret (64 caractères en base64)
powershell -Command "$bytes = New-Object byte[] 48; (New-Object Security.Cryptography.RNGCryptoServiceProvider).GetBytes($bytes); [Convert]::ToBase64String($bytes)" > temp_jwt.txt
set /p JWT_SECRET=<temp_jwt.txt
del temp_jwt.txt
echo JWT_SECRET=%JWT_SECRET%
echo.

REM Générer mot de passe admin aléatoire
powershell -Command "$bytes = New-Object byte[] 16; (New-Object Security.Cryptography.RNGCryptoServiceProvider).GetBytes($bytes); [Convert]::ToBase64String($bytes)" > temp_pwd.txt
set /p ADMIN_PASSWORD=<temp_pwd.txt
del temp_pwd.txt
echo ADMIN_PASSWORD=%ADMIN_PASSWORD%
echo.

echo === Copiez ces valeurs dans votre fichier .env ===
echo.
echo IMPORTANT: Conservez ces secrets en lieu sur!
pause
