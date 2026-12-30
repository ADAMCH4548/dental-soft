# DentalSoft

Ce socle Java Swing regroupe l’authentification, les profils et la gestion des patients. Les classes et le JAR conservent le nom DentalPro du projet de départ.

## Démarrage local

1. Installez le JDK 27, Maven et MySQL.
2. Exécutez [schema.sql](src/main/resources/db/schema.sql) dans une instance de développement. **Le script recrée les tables** et charge des données de démonstration.
3. Copiez `application.properties.example` dans `src/main/resources/application.properties`. Renseignez votre utilisateur MySQL et son mot de passe dans la copie locale, ignorée par Git.
4. Depuis la racine, lancez `mvn clean package`, puis `java -jar target/DentalPro-Auth-1.0-SNAPSHOT.jar`.

Consultez la [documentation du socle](src/main/resources/README.md) pour les rôles, les comptes de démonstration et les fonctionnalités. Réservez ces comptes aux essais locaux.

## Sprint 1

Le dossier médical lie chaque patient à son numéro de dossier et au médecin créateur.
L’administrateur gère les comptes du personnel depuis la rubrique **Comptes du personnel**.
Les médecins et les secrétaires conservent la gestion des patients.

Pour une base créée avec le commit initial, exécutez uniquement
[s1_comptes.sql](src/main/resources/db/s1_comptes.sql) puis reconnectez-vous.
Ce script attribue les droits de gestion des comptes à l’administration et réserve les accès patients
aux médecins et aux secrétaires. Pour une nouvelle installation, le schéma complet suffit.

Lancez `mvn test` pour vérifier les deux modules avec une base H2 temporaire.
