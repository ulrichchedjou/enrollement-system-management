#!/bin/bash

echo "=== Démarrage de SignUpManager en mode développement ==="
echo ""

# Charger les variables d'environnement depuis .env
if [ -f .env ]; then
    echo "Chargement des variables d'environnement depuis .env..."
    export $(cat .env | grep -v '^#' | xargs)
    echo "Variables chargées avec succès"
else
    echo "ERREUR: Fichier .env non trouvé!"
    echo "Copiez .env.example vers .env et configurez les valeurs"
    exit 1
fi

echo ""
echo "Démarrage de l'application..."
echo ""

./mvnw spring-boot:run
