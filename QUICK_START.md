# Guide de Démarrage Rapide - SignUpManager

## 🚀 Démarrage en 5 minutes

### Étape 1: Prérequis
- Java 21 installé
- Maven installé (ou utiliser mvnw inclus)
- Git (optionnel)

### Étape 2: Configuration des variables d'environnement

#### Option A: Utiliser le fichier .env fourni (développement uniquement)
Le fichier `.env` est déjà configuré avec des valeurs de développement.

#### Option B: Générer des secrets sécurisés (recommandé)

**Windows:**
```cmd
generate-secrets.bat
```

**Linux/Mac:**
```bash
chmod +x generate-secrets.sh
./generate-secrets.sh
```

Copiez les valeurs générées dans le fichier `.env`

### Étape 3: Démarrer l'application

**Windows:**
```cmd
start-dev.bat
```

**Linux/Mac:**
```bash
chmod +x start-dev.sh
./start-dev.sh
```

**Ou avec Maven directement:**
```bash
./mvnw spring-boot:run
```

### Étape 4: Vérifier que l'application fonctionne

Ouvrez votre navigateur: http://localhost:8080

Console H2: http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:mem:testdb`
- Username: `sa`
- Password: (vide)

### Étape 5: Tester l'authentification

#### Avec cURL:

**1. Se connecter:**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"admin@signupmanager.local\",\"password\":\"Admin123!@#SecurePassword\"}"
```

**2. Utiliser le token reçu:**
```bash
curl -X GET http://localhost:8080/api/auth/sessions \
  -H "Authorization: Bearer VOTRE_TOKEN_ICI"
```

#### Avec Postman:

1. Importez le fichier `postman_collection.json`
2. Exécutez la requête "Login"
3. Les tokens seront automatiquement sauvegardés
4. Testez les autres endpoints

## 📋 Comptes par défaut

### Administrateur
- **Email:** admin@signupmanager.local
- **Mot de passe:** Admin123!@#SecurePassword

⚠️ **IMPORTANT:** Changez ces credentials en production!

## 🔧 Configuration avancée

### Variables d'environnement requises

```bash
# JWT (OBLIGATOIRE)
JWT_SECRET=votre_secret_jwt_64_caracteres_minimum

# Admin (OBLIGATOIRE)
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=VotreMotDePasseSecurise123!

# OAuth2 (OPTIONNEL)
GOOGLE_CLIENT_ID=...
GOOGLE_CLIENT_SECRET=...
MICROSOFT_CLIENT_ID=...
MICROSOFT_CLIENT_SECRET=...

# Email (OPTIONNEL)
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=...
SMTP_PASSWORD=...
```

## 🧪 Exécuter les tests

```bash
./mvnw test
```

## 📚 Documentation complète

- [Configuration Authentification](AUTHENTICATION_SETUP.md)
- [API Documentation](http://localhost:8080/swagger-ui.html) (à venir)

## 🐛 Résolution de problèmes

### Erreur: "JWT secret non configuré"
➜ Vérifiez que `JWT_SECRET` est défini dans `.env`

### Erreur: "Admin par défaut non créé"
➜ Vérifiez que `ADMIN_EMAIL` et `ADMIN_PASSWORD` sont définis

### Port 8080 déjà utilisé
➜ Changez le port dans `application.properties`:
```properties
server.port=8081
```

### Base de données H2 ne démarre pas
➜ Vérifiez les logs dans la console

## 📞 Support

Pour toute question, consultez:
- [AUTHENTICATION_SETUP.md](AUTHENTICATION_SETUP.md) - Guide complet d'authentification
- [Issues GitHub](https://github.com/votre-repo/issues) - Signaler un bug

## ✅ Checklist de démarrage

- [ ] Java 21 installé
- [ ] Variables d'environnement configurées dans `.env`
- [ ] Application démarrée sans erreur
- [ ] Login admin fonctionne
- [ ] Tests passent avec succès
- [ ] Collection Postman importée et testée

## 🎯 Prochaines étapes

1. **Activer 2FA** pour votre compte admin
2. **Créer des agents** via l'interface admin
3. **Tester le workflow** d'inscription
4. **Configurer OAuth2** (Google/Microsoft)
5. **Configurer l'envoi d'emails** SMTP

Bon développement! 🚀
