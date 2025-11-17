#!/bin/bash

# Script de génération de secrets sécurisés pour l'application

echo "=== Génération des secrets pour SignUpManager ==="
echo ""

# Générer JWT Secret (64 caractères)
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
echo "JWT_SECRET=$JWT_SECRET"
echo ""

# Générer mot de passe admin aléatoire
ADMIN_PASSWORD=$(openssl rand -base64 16 | tr -d '\n')
echo "ADMIN_PASSWORD=$ADMIN_PASSWORD"
echo ""

echo "=== Copiez ces valeurs dans votre fichier .env ==="
echo ""
echo "IMPORTANT: Conservez ces secrets en lieu sûr!"
