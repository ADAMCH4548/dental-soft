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

Pour une base créée avec le commit initial, exécutez
[s1_comptes.sql](src/main/resources/db/s1_comptes.sql) avant la migration du catalogue.
Ce script attribue les droits de gestion des comptes à l’administration et réserve les accès patients
aux médecins et aux secrétaires. Pour une nouvelle installation, le schéma complet suffit.

Le médecin consulte, crée, modifie et désactive les actes via **Actes médicaux**.
Sur une base existante, exécutez [s1_catalogue.sql](src/main/resources/db/s1_catalogue.sql)
puis reconnectez-vous pour recharger les privilèges. Ce script conserve les tarifs existants.

Lancez `mvn test` pour vérifier les modules avec une base H2 temporaire.

### Agenda

Sur une installation existante, appliquez [s1_agenda.sql](src/main/resources/db/s1_agenda.sql)
puis reconnectez-vous. Le médecin et le secrétariat peuvent planifier les rendez-vous,
consulter la semaine et annuler une réservation. La table consultation permet à l’agenda
de détecter les visites liées. La saisie clinique relève du sprint suivant.

### Calcul des factures

Sur une base existante, exécutez [s1_factures.sql](src/main/resources/db/s1_factures.sql)
après les migrations du catalogue et de l’agenda. Pour une installation neuve, utilisez simplement le schéma complet.

Le service `InvoiceDraftService` crée un brouillon à partir des actes d’une consultation validée.
Il conserve les prix appliqués et refuse une deuxième facture pour la même consultation.
Le sprint 1 couvre le calcul et la persistance. L’écran de facturation, la validation et l’export PDF relèvent du sprint 2.

## Sprint 2

Pour une base déjà à jour du sprint 1, appliquez les scripts suivants dans MySQL puis reconnectez-vous.
Pour une installation neuve, seul le schéma complet est nécessaire.

1. [Facturation](src/main/resources/db/s2_factures.sql) pour valider les factures et les exporter en PDF.
2. [Consultations](src/main/resources/db/s2_consultations.sql) pour ouvrir une visite depuis le dossier médical.
3. [Salle d’attente](src/main/resources/db/waiting-room.sql) pour gérer les arrivées et démarrer les soins.
4. [Cabinet](src/main/resources/db/s2_cabinet.sql) pour personnaliser les coordonnées sur les factures.

Le médecin et le secrétariat retrouvent les rendez-vous, les visites ouvertes et les brouillons de facture
dans **Tableau de bord du jour**. Le secrétariat ne reçoit pas les observations ni les diagnostics.
### Ordonnances et certificats

Sur une base existante, appliquez [s2_documents.sql](src/main/resources/db/s2_documents.sql)
après les migrations précédentes. Le médecin peut ouvrir **Ordonnances et certificats** depuis
la consultation du dossier patient. Seul le médecin responsable de la visite peut créer les documents.
Le bouton **Exporter en PDF** reprend les coordonnées du cabinet.

## Sprint 3

Sur une base existante, appliquez [s3_analytics.sql](src/main/resources/db/s3_analytics.sql)
après les migrations du sprint 2, puis reconnectez-vous. Le schéma initial inclut déjà ces droits.

- Le tableau de bord du jour présente la file d’attente dès la connexion du médecin ou du secrétariat.
- Le secrétariat reçoit les appels du médecin dans le bandeau supérieur.
- Depuis la fiche patient, ouvrez l’historique ou le dossier médical pour retrouver les consultations et les actes.
- Dans **Statistiques**, le médecin consulte son activité et l’administrateur celle du cabinet. Les résultats sont exportables en CSV.
