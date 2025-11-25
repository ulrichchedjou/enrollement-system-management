# 🎓 Plateforme d'Inscription en Ligne avec Workflow Automatisé

> **Système complet de gestion des inscriptions avec workflow intelligent, notifications temps réel et chat intégré**

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.7-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## 🏗️ **Architecture Générale**

### **Stack Technique**
- **Backend** : Spring Boot 3 + Java 21
- **Base de données** : H2 (dev) / PostgreSQL (prod)
- **Sécurité** : JWT + OAuth2 (Google, Microsoft)
- **Temps réel** : WebSocket + STOMP
- **Cache** : Redis (reactive)
- **Build** : Maven

### **Patterns Architecturaux**
- **Microservices-ready** : Services modulaires
- **Event-driven** : Notifications temps réel
- **Repository Pattern** : Accès données
- **DTO Pattern** : Transfert sécurisé

---

## 👥 **Gestion des Utilisateurs**

### **Types d'Utilisateurs**
| Rôle | Permissions | Fonctionnalités |
|------|-------------|-----------------|
| **USER** | Inscription, suivi dossier | Portail personnel, chat |
| **AGENT** | Validation dossiers | Dashboard agent, gestion charge |
| **ADMIN** | Contrôle total | Monitoring, modération, stats |

### **Authentification Multi-Canaux**
1. **OAuth2** : Google, Microsoft (automatique)
2. **Manuel** : Email/mot de passe (formulaire complet)
3. **JWT** : Tokens 24h pour sessions sécurisées

---

## 📋 **Workflow d'Inscription (5 Étapes)**

### **Processus Automatisé**
```
SOUMISE → PRE_VALIDATION → CONTROLE_MANUEL → VALIDEE/REJETEE
   ↓           ↓               ↓              ↓
Email      Validation      Attribution    Notification
bienvenue  automatique     agent          finale
(2min)     (règles)        (charge)       (email)
```

### **Règles de Pré-validation**
- **Nom/Prénom** : Alphabet uniquement
- **Âge** : ≥16 ans (calcul automatique)
- **Email** : Format + validation externe
- **Téléphone** : Format international
- **Formation** : Non-chevauchement périodes

---

## 📄 **Gestion Documentaire Avancée**

### **Validation Multi-Niveaux**
1. **Format** : PDF, JPG, PNG (max 5Mo diplômes)
2. **Antivirus** : Scan ClamAV automatique avant stockage
3. **Détection fraude** : Hash documents, doublons
4. **Analyse spécialisée** :
   - **CNI** : Vérification recto/verso
   - **Relevé notes** : OCR partiel
   - **Acte naissance** : Détection filigrane
   - **Photo** : Ratio 3.5x4.5cm + détection visage

### **Stockage Sécurisé**
- **Arborescence** : `/uploads/{inscriptionId}/{uuid_filename}`
- **Chiffrement** : PII au repos
- **Audit** : Traçabilité complète
- **Scan antivirus** : Tous les fichiers uploadés sont scannés

---

## 🤖 **Système d'Agents Intelligents**

### **Attribution Optimale**
- **Charge équilibrée** : Agent avec minimum de dossiers
- **Limite configurable** : 10 dossiers/agent max
- **Statuts** : ACTIF, SURCHARGE, CONGE, INACTIF
- **Spécialisation** : Par type de formation

### **Monitoring Automatique**
- **Alertes** : Dossiers bloqués >48h
- **Réaffectation** : En cas de surcharge
- **Métriques** : Temps traitement, taux validation

---

## 📊 **Analytics & Reporting**

### **Statistiques Temps Réel**
- **Inscriptions** : Total, aujourd'hui, par statut
- **Agents** : Charge, performance, disponibilité
- **Workflow** : Taux complétion par étape
- **Géographique** : Carte thermique par région

### **Tableaux de Bord**
1. **Utilisateur** : Progression dossier, timeline
2. **Agent** : Dossiers assignés, priorités
3. **Admin** : Vue globale, santé système

---

## 🔔 **Notifications Temps Réel**

### **Système Multi-Canal**
- **WebSocket** : Notifications instantanées
- **Email** : Templates MJML personnalisés
- **In-app** : Historique notifications
- **SMS** : Rappels optionnels

### **Types de Notifications**
| Type | Destinataire | Déclencheur |
|------|--------------|-------------|
| **STATUS_UPDATE** | USER | Changement statut |
| **AGENT_TASK** | AGENT | Nouveau dossier |
| **SYSTEM_ALERT** | ADMIN | Erreur système |
| **DOCUMENT_REQUIRED** | USER | Documents manquants |

---

## 💬 **Chat Temps Réel**

### **Fonctionnalités**
- **Chat public** : Communication générale
- **Messages privés** : 1-to-1 sécurisé
- **Historique** : Sauvegarde permanente
- **Statuts** : En ligne, hors ligne, dernière vue

### **Modération Administrative**
- **Blocage utilisateurs** : Temporaire/permanent
- **Suppression messages** : Modération contenu
- **Surveillance** : Monitoring conversations
- **Statistiques** : Utilisation chat

---

## 🔐 **Sécurité & Audit**

### **Protection Multi-Niveaux**
- **Anti-brute force** : 5 tentatives, blocage 15min
- **Chiffrement** : PII au repos, JWT sécurisés
- **CAPTCHA** : Protection formulaires
- **Validation** : Sanitisation entrées

### **Audit Complet**
- **Traçabilité** : Toutes actions utilisateurs
- **Logs sécurisés** : Horodatage, utilisateur, action
- **Détection fraude** : Documents, comportements
- **Conformité** : RGPD ready

---

## 🌐 **Intégrations Externes**

### **APIs Tierces**
1. **Validation email** : Hunter.io
2. **Établissements** : API Éducation Nationale
3. **Géolocalisation** : API Adresse Gouv
4. **CRM** : Synchronisation automatique

### **Services Cloud**
- **Stockage** : AWS S3 compatible
- **Email** : SMTP configurable
- **Monitoring** : Actuator endpoints

---

## 🚀 **Installation & Démarrage**

### **Prérequis**
- Java 21+
- Maven 3.8+
- Redis (optionnel)
- PostgreSQL (production)
- ClamAV (pour scan antivirus)

### **Installation ClamAV**

Le système intègre un scan antivirus automatique pour tous les fichiers uploadés. ClamAV est utilisé pour détecter les virus et malwares avant le stockage des documents.

#### **Linux (Ubuntu/Debian)**
```bash
sudo apt-get update
sudo apt-get install clamav clamav-daemon
sudo systemctl start clamav-daemon
sudo systemctl enable clamav-daemon

# Mettre à jour les signatures de virus
sudo freshclam
```

#### **macOS**
```bash
brew install clamav
brew services start clamav

# Mettre à jour les signatures de virus
freshclam
```

#### **Windows**
Télécharger depuis [ClamAV Downloads](https://www.clamav.net/downloads) et suivre les instructions d'installation.

#### **Docker**
```bash
docker run -d -p 3310:3310 --name clamav clamav/clamav:latest
```

#### **Configuration Antivirus**

Les propriétés suivantes sont disponibles dans `application.properties` :

| Propriété | Description | Valeur par défaut |
|-----------|-------------|-------------------|
| `app.antivirus.enabled` | Active/désactive le scan antivirus | `true` |
| `app.antivirus.clamav.host` | Hôte du serveur ClamAV | `localhost` |
| `app.antivirus.clamav.port` | Port du serveur ClamAV | `3310` |

**Comportement du système :**
- ✅ **Fichier propre** : Le document est stocké normalement
- ❌ **Virus détecté** : Le fichier est supprimé immédiatement, l'upload est rejeté, et les admins sont notifiés
- ⚠️ **Échec du scan** : Le fichier est rejeté par sécurité (fail-safe)
- 🔕 **Scan désactivé** : Les fichiers sont acceptés sans scan (non recommandé en production)

**Note** : En production, il est fortement recommandé de garder `app.antivirus.enabled=true` pour la sécurité.

### **Configuration**
```bash
# Cloner le projet
git clone https://github.com/kfokam48/signUpManager.git
cd signUpManager

# Configuration OAuth2
export GOOGLE_CLIENT_ID=your-google-client-id
export GOOGLE_CLIENT_SECRET=your-google-client-secret
export MICROSOFT_CLIENT_ID=your-microsoft-client-id
export MICROSOFT_CLIENT_SECRET=your-microsoft-client-secret

# Configuration SMTP
export SMTP_HOST=smtp.gmail.com
export SMTP_USERNAME=your-email@gmail.com
export SMTP_PASSWORD=your-app-password

# Configuration Antivirus (optionnel)
export ANTIVIRUS_ENABLED=true        # Active/désactive le scan antivirus (défaut: true)
export CLAMAV_HOST=localhost         # Hôte du serveur ClamAV (défaut: localhost)
export CLAMAV_PORT=3310              # Port du serveur ClamAV (défaut: 3310)

# Démarrage
mvn spring-boot:run
```

### **Accès Application**
- **Application** : http://localhost:8080
- **Console H2** : http://localhost:8080/h2-console
- **Actuator** : http://localhost:8080/actuator
- **WebSocket** : ws://localhost:8080/ws

---

## 📈 **APIs Exposées**

### **Endpoints Principaux**

#### **Inscription**
```http
POST /api/inscriptions/manual
POST /oauth2/authorization/{provider}
```

#### **Suivi**
```http
GET /portal/dossier?token={jwt}
GET /portal/dossier/timeline
```

#### **Documents**
```http
POST /api/documents/upload
GET /api/documents/{path}
```

#### **Analytics**
```http
GET /api/stats/realtime
GET /api/stats/heatmap
GET /api/stats/completion
```

#### **Administration**
```http
GET /admin/dashboard
GET /admin/system/health
GET /admin/users/activities
POST /admin/notifications/broadcast
```

#### **Chat**
```http
WebSocket /ws
GET /api/chat/messages/public
GET /api/chat/users/online
POST /api/chat/admin/block/{userId}
DELETE /api/chat/admin/message/{messageId}
```

#### **Agents**
```http
GET /agent/{username}/dashboard
POST /agent/dossier/{id}/validate
POST /agent/dossier/{id}/reject
```

---

## 🏛️ **Structure du Projet**

```
signUpManager/
├── src/main/java/com/kfokam48/signUpManager/
│   ├── config/          # Configurations (Security, WebSocket)
│   ├── controller/      # Contrôleurs REST
│   ├── dto/            # Data Transfer Objects
│   ├── entity/         # Entités JPA
│   ├── repository/     # Repositories Spring Data
│   ├── service/        # Services métier
│   └── SignUpManagerApplication.java
├── src/main/resources/
│   ├── static/         # Ressources statiques
│   ├── templates/      # Templates email
│   └── application.properties
├── uploads/            # Stockage documents
├── pom.xml
└── README.md
```

---

## 🎯 **Fonctionnalités Clés**

### **Innovation**
✅ **Workflow automatisé** 5 étapes  
✅ **OCR intelligent** documents  
✅ **Attribution agents** optimisée  
✅ **Chat temps réel** intégré  
✅ **Analytics avancées**  

### **Sécurité**
✅ **Multi-authentification**  
✅ **Audit complet**  
✅ **Détection fraude**  
✅ **Chiffrement PII**  

### **UX/DX**
✅ **Notifications temps réel**  
✅ **Portail suivi** intuitif  
✅ **Dashboard agents** efficace  
✅ **Interface admin** complète  

---

## 📊 **Métriques & Performance**

### **Optimisations**
- **Cache Redis** : Sessions, données fréquentes
- **Requêtes optimisées** : JPA queries, indexation
- **Async processing** : Validation email, OCR
- **WebSocket** : Communication temps réel efficace

### **Monitoring**
- **Métriques** : CPU, mémoire, DB connections
- **Health checks** : Endpoints santé
- **Alertes** : Seuils configurables

---

## 🧪 **Tests**

```bash
# Tests unitaires
mvn test

# Tests d'intégration
mvn integration-test

# Coverage
mvn jacoco:report
```

---

## 🚀 **Déploiement**

### **Docker**
```dockerfile
FROM openjdk:21-jdk-slim
COPY target/signUpManager-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
```

### **Production**
```bash
# Build
mvn clean package -Pprod

# Variables d'environnement
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL=postgresql://localhost:5432/signupmanager
export REDIS_URL=redis://localhost:6379

# Démarrage
java -jar target/signUpManager-0.0.1-SNAPSHOT.jar
```

---

## 📋 **Roadmap**

### **Version 2.0**
- [ ] Interface web complète (React/Vue.js)
- [ ] API mobile (React Native/Flutter)
- [ ] IA pour validation automatique documents
- [ ] Intégration blockchain pour certificats
- [ ] Multi-tenant support

### **Version 1.1**
- [ ] Export Excel/PDF avancé
- [ ] Rapports personnalisés
- [ ] Intégration calendrier
- [ ] Notifications push mobile

---

## 🤝 **Contribution**

1. Fork le projet
2. Créer une branche feature (`git checkout -b feature/AmazingFeature`)
3. Commit les changements (`git commit -m 'Add AmazingFeature'`)
4. Push vers la branche (`git push origin feature/AmazingFeature`)
5. Ouvrir une Pull Request

---

## 📄 **Licence**

Ce projet est sous licence MIT. Voir le fichier [LICENSE](LICENSE) pour plus de détails.