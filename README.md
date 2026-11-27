# Reservation de salles

Application Java Swing de gestion des salles et des réservations. Java 17 ou supérieur est nécessaire sur chaque poste. Le serveur TCP utilise MariaDB (par exemple, le service **MySQL** de XAMPP). Son pilote JDBC est intégré à `ReservationServer.jar`. Le client Swing et son thème FlatLaf sont intégrés à `ReservationSalles.jar`.

### 1. Préparer la base sur une installation neuve

Démarre MySQL dans XAMPP. Garde les deux JAR, `sql/` et `database.properties` à la racine du projet. Si la base existe déjà, passe directement à l’étape 2. Pour une installation neuve, vérifie les identifiants MariaDB dans `database.properties`, ouvre PowerShell dans le dossier du projet et exécute une fois la commande suivante.

```powershell
java -jar ReservationSalles.jar init
```

### 2. Démarrer le serveur

```powershell
java -jar ReservationServer.jar
```

Laisse ce terminal ouvert. Le serveur lit `database.properties` à côté de son JAR, se connecte à la base existante et écoute sur le port TCP 5000.

### 3. Ouvrir le client

Dans un deuxième terminal, place dans le meme dossier, lance l’application.

```powershell
java -jar ReservationSalles.jar
```

Sur le même PC, garde l’adresse `127.0.0.1`. Sur un autre poste, lance le JAR client et renseigne l’adresse du serveur. Pour ouvrir plusieurs clients, relance la même commande dans d’autres terminaux.

| Compte de demonstration | E-mail | Mot de passe |
|---|---|---|
| Administrateur | admin@ds.ma | Admin123! |
| Sara | sara@ds.ma | Etude123! |
| Yassine | yassine@ds.ma | Cours123! |

Le **Tableau de bord** affiche les statistiques et les reservations à venir. Dans le menu latéral, la page **Salles** permet à l’administrateur de gerer le catalogue. Pour reserver, ouvre **Reservations → Nouvelle reservation**, clique sur un jour du calendrier, choisis les heures et les minutes, renseigne le motif puis clique sur **Reserver**.

Pour arreter l’application, ferme les fenetres clientes, puis utilise **Ctrl+C** dans le terminal du serveur.

