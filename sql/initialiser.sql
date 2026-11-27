CREATE DATABASE IF NOT EXISTS ReservationDB CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ReservationDB;

CREATE TABLE IF NOT EXISTS Utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    motDePasse VARCHAR(128) NOT NULL,
    role ENUM('ADMIN','UTILISATEUR') NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Salle (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(80) NOT NULL,
    capacite INT NOT NULL CHECK (capacite > 0),
    disponible BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Reservation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    idUtilisateur INT NOT NULL,
    idSalle INT NOT NULL,
    date DATE NOT NULL,
    heureDebut TIME NOT NULL,
    heureFin TIME NOT NULL,
    motif VARCHAR(240) NOT NULL,
    statut ENUM('CONFIRMEE','ANNULEE') NOT NULL DEFAULT 'CONFIRMEE',
    FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(id),
    FOREIGN KEY (idSalle) REFERENCES Salle(id),
    CHECK (heureDebut < heureFin),
    INDEX calendrier (idSalle, date, statut, heureDebut, heureFin)
) ENGINE=InnoDB;

INSERT INTO Utilisateur (nom,email,motDePasse,role) VALUES
('Administration','admin@ds.ma','5ac606a3155c4b795a23b16b66a5cc7e$55bd9140dd2bfdfbfb7d418f6e83a8eabe6e270c05ad784a19e6b4e048a88ed5','ADMIN'),
('Sara','sara@ds.ma','d70dc5e4b26574bbae6e8072ff6c5ca9$2a59059a386d86b31e198f1c4a141729894f38be4cc9d4dde786578808832282','UTILISATEUR'),
('Yassine','yassine@ds.ma','4efaefa6d05b7392ed92658fa6e2e89c$730a7e9db3b922af3c92fff105bf0c202c1abe58cc5bb5455b7849f53c07c86f','UTILISATEUR')
ON DUPLICATE KEY UPDATE email=VALUES(email);

INSERT INTO Salle (nom,type,capacite,disponible) VALUES
('Atlas','Réunion',12,TRUE),('Toubkal','Informatique',30,TRUE),('Rif','Amphithéâtre',80,TRUE)
ON DUPLICATE KEY UPDATE nom=VALUES(nom);
