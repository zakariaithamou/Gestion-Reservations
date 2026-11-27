# Gestion des Réservations de Salles (ENSA Safi)

Application Java Client-Serveur de gestion des réservations de salles avec MySQL, JDBC, Sockets TCP, Multithreading, Swing et gestion de fichiers.

## Fonctionnalités

1. **Base de données & JDBC (`model`, `dao`)**
   - Base MySQL `ReservationDB` (`Utilisateur`, `Salle`, `Reservation`).
   - Classes métier sérialisables (`Serializable`).
   - Accès aux données via `PreparedStatement` avec détection atomique des chevauchements horaires (`heureDebut < nouvelleHeureFin AND heureFin > nouvelleHeureDebut` avec `statut <> 'ANNULEE'` et `FOR UPDATE`).
2. **Réseau TCP & Sérialisation (`network`)**
   - Architecture Client-Serveur sur le port `5000` (`ServerSocket` / `Socket`).
   - Échange d'objets sérialisés `Request` et `Response` via `ObjectInputStream` et `ObjectOutputStream`.
3. **Threads & Synchronisation**
   - Un thread `ClientHandler` (`Runnable`) par client connecté.
   - Synchronisation des opérations critiques (ajout, modification, annulation, suppression de réservations et gestion des salles).
4. **Interface graphique Swing (`ui`)**
   - Fenêtre d'authentification (`LoginFrame`).
   - Tableau de bord statistiques (`DashboardPanel`).
   - Gestion des réservations avec recherche et `JTable` (`ReservationPanel`).
   - Interface administrateur de gestion des salles (`SalleAdminPanel`, visible pour le rôle `ADMIN`).
   - Exécution non bloquante des appels réseau via `SwingWorker` (`SwingWorkerHelper`).
5. **Gestion des fichiers (`utils`)**
   - Journalisation automatique des opérations dans `logs.txt` (`LogManager`).
   - Exportation des réservations en fichier CSV et sauvegarde/chargement binaire par sérialisation Java (`ReservationFileManager`).
6. **Tests & Validation**
   - Tests JDBC (`TestDB`), concurrence (`TestConcurrence`) et validation complète (`TestValidationComplet`).

---

## Structure du projet

```text
GestionReservations/
├── dist/
│   ├── ReservationServer.jar
│   └── ReservationClient.jar
├── lib/
│   └── mysql-connector-j-9.6.0.jar
├── src/
│   ├── model/
│   │   ├── Reservation.java
│   │   ├── Salle.java
│   │   └── Utilisateur.java
│   ├── dao/
│   │   ├── DatabaseConnection.java
│   │   ├── ReservationDAO.java
│   │   ├── SalleDAO.java
│   │   └── UtilisateurDAO.java
│   ├── network/
│   │   ├── ClientHandler.java
│   │   ├── Request.java
│   │   ├── ReservationClient.java
│   │   ├── ReservationServer.java
│   │   └── Response.java
│   ├── ui/
│   │   ├── DashboardPanel.java
│   │   ├── LoginFrame.java
│   │   ├── MainFrame.java
│   │   ├── ReservationPanel.java
│   │   ├── SalleAdminPanel.java
│   │   └── SwingWorkerHelper.java
│   ├── utils/
│   │   ├── LogManager.java
│   │   └── ReservationFileManager.java
│   ├── TestDB.java
│   ├── TestConcurrence.java
│   └── TestValidationComplet.java
├── schema.sql
└── ReservationDB_export.sql
```

---

## Prérequis & Configuration MySQL

- **JDK 17**
- **MySQL** en cours d'exécution sur `localhost:3306` (`user: root`, `password: ""`)
- Importer la base de données avec `schema.sql` (création fraîche) ou `ReservationDB_export.sql` (export complet) :

```sql
SOURCE schema.sql;
```

### Comptes de test

| Nom | Email | Mot de passe | Rôle |
| --- | --- | --- | --- |
| Admin Principal | `admin@ensa.ma` | `admin123` | `ADMIN` |
| Zakaria | `zakariaaithamou0@gmail.com` | `pass123` | `USER` |
| Sara | `sara@ensa.ma` | `pass123` | `USER` |

---

## Exécution

### Option 1 : Via les fichiers `.jar` (recommandé)

Ouvrir deux terminaux dans le dossier du projet (en s'assurant que le port `5000` est libre) :

**Terminal 1 — Serveur :**
```bash
java -jar dist/ReservationServer.jar
```

**Terminal 2 — Client Swing :**
```bash
java -jar dist/ReservationClient.jar
```

*(Sous PowerShell sans `java` dans le `PATH`, utiliser `& "C:\Users\Abdessamad AH\.jdks\temurin-17.0.20.1\bin\java.exe" -jar ...`.)*

### Option 2 : Depuis IntelliJ IDEA

1. Lancer `network.ReservationServer` (`src/network/ReservationServer.java`).
2. Lancer `ui.LoginFrame` (`src/ui/LoginFrame.java`).

---

## Tests disponibles

- `src/TestDB.java` : teste la connexion JDBC, l'authentification, les salles et le blocage de chevauchement.
- `src/TestConcurrence.java` : teste 3 clients simultanés avec réservations concurrentes (nécessite `ReservationServer` actif sur le port `5000`).
- `src/TestValidationComplet.java` : suite complète couvrant authentification, CRUD, 3 clients simultanés, réservations concurrentes, fichiers (`logs.txt`, CSV, binaire) et perte de connexion serveur.
