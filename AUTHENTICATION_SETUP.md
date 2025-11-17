# Configuration de l'Authentification

## Variables d'environnement requises

### Authentification
```bash
# JWT Secret (minimum 32 caractères)
JWT_SECRET=votre_secret_jwt_tres_long_et_securise_minimum_32_caracteres

# Admin par défaut
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=VotreMotDePasseSecurise123!@#
```

### OAuth2
```bash
GOOGLE_CLIENT_ID=votre_google_client_id
GOOGLE_CLIENT_SECRET=votre_google_client_secret

MICROSOFT_CLIENT_ID=votre_microsoft_client_id
MICROSOFT_CLIENT_SECRET=votre_microsoft_client_secret
```

### Email
```bash
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=votre_email@gmail.com
SMTP_PASSWORD=votre_mot_de_passe_application
```

### APIs Externes
```bash
EMAIL_VALIDATION_API_KEY=votre_cle_api_hunter_io
CRM_TOKEN=votre_token_crm
EXTERNAL_API_KEY=votre_cle_api_externe
```

## Fonctionnalités implémentées

### 1. Authentification à deux facteurs (2FA)
- Configuration via QR code
- Validation avec Google Authenticator
- Codes de secours (10 codes)
- Activation/désactivation

**Endpoints:**
- `POST /api/2fa/setup` - Générer le secret et QR code
- `POST /api/2fa/verify` - Vérifier et activer 2FA
- `POST /api/2fa/disable` - Désactiver 2FA
- `POST /api/2fa/backup-codes` - Générer codes de secours
- `GET /api/2fa/status` - Statut 2FA

### 2. Refresh Tokens
- Durée de vie: 30 jours
- Révocation individuelle ou globale
- Nettoyage automatique des tokens expirés

**Endpoints:**
- `POST /api/auth/refresh` - Rafraîchir le token d'accès

### 3. Gestion des sessions
- Tracking des sessions actives
- Information: IP, User-Agent, Device
- Révocation de sessions

**Endpoints:**
- `GET /api/auth/sessions` - Liste des sessions actives
- `DELETE /api/auth/sessions/{sessionId}` - Révoquer une session
- `DELETE /api/auth/sessions` - Révoquer toutes les sessions

### 4. Politique de mots de passe
- Minimum 12 caractères
- Majuscule, minuscule, chiffre, caractère spécial
- Historique des 5 derniers mots de passe
- Détection de motifs courants

**Endpoints:**
- `POST /api/auth/change-password` - Changer le mot de passe

### 5. Rate Limiting
- 5 tentatives de connexion par seconde
- Verrouillage après 5 échecs
- Durée de verrouillage: 15 minutes

### 6. Audit et sécurité
- Logging de toutes les tentatives de connexion
- Tracking des changements de mot de passe
- Détection de comptes verrouillés

## Exemple d'utilisation

### 1. Connexion simple
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "MotDePasse123!"
  }'
```

### 2. Connexion avec 2FA
```bash
# Première requête
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "MotDePasse123!"
  }'

# Réponse: {"requires2FA": true}

# Deuxième requête avec code 2FA
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "MotDePasse123!",
    "twoFactorCode": "123456"
  }'
```

### 3. Configuration 2FA
```bash
# Générer le secret
curl -X POST http://localhost:8080/api/2fa/setup \
  -H "Authorization: Bearer YOUR_TOKEN"

# Vérifier et activer
curl -X POST http://localhost:8080/api/2fa/verify \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"code": "123456"}'
```

### 4. Rafraîchir le token
```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
```

### 5. Changer le mot de passe
```bash
curl -X POST http://localhost:8080/api/auth/change-password \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "oldPassword": "AncienMotDePasse123!",
    "newPassword": "NouveauMotDePasse456!@",
    "confirmPassword": "NouveauMotDePasse456!@"
  }'
```

### 6. Gérer les sessions
```bash
# Lister les sessions
curl -X GET http://localhost:8080/api/auth/sessions \
  -H "Authorization: Bearer YOUR_TOKEN"

# Révoquer une session
curl -X DELETE http://localhost:8080/api/auth/sessions/SESSION_ID \
  -H "Authorization: Bearer YOUR_TOKEN"

# Révoquer toutes les sessions
curl -X DELETE http://localhost:8080/api/auth/sessions \
  -H "Authorization: Bearer YOUR_TOKEN"
```

## Sécurité

### CSRF Protection
- Activé par défaut
- Token CSRF dans les cookies
- Exceptions: `/api/auth/login`, `/api/auth/register`

### Password Encoder
- BCrypt avec coût 12
- Salage automatique

### Rate Limiting
- Protection contre brute force
- Verrouillage temporaire

### Audit
- Toutes les tentatives de connexion loggées
- Historique des mots de passe
- Tracking des sessions

## Recommandations de production

1. **JWT Secret**: Générer un secret aléatoire de 64+ caractères
2. **HTTPS**: Toujours utiliser HTTPS en production
3. **CORS**: Configurer les origines autorisées
4. **Rate Limiting**: Ajuster selon vos besoins
5. **Monitoring**: Surveiller les tentatives de connexion échouées
6. **Backup**: Sauvegarder régulièrement la base de données
7. **2FA**: Encourager tous les utilisateurs à activer 2FA
8. **Sessions**: Nettoyer régulièrement les sessions inactives
