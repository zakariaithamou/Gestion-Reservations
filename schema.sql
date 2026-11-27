

CREATE DATABASE IF NOT EXISTS ReservationDB
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ReservationDB;

CREATE TABLE IF NOT EXISTS Utilisateur (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    motDePasse VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL
);


CREATE TABLE IF NOT EXISTS Salle (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    capacite INT NOT NULL,
    disponible TINYINT(1) DEFAULT 1
);


CREATE TABLE IF NOT EXISTS Reservation (
    id INT AUTO_INCREMENT PRIMARY KEY,
    idUtilisateur INT NOT NULL,
    idSalle INT NOT NULL,
    date DATE NOT NULL,
    heureDebut TIME NOT NULL,
    heureFin TIME NOT NULL,
    motif VARCHAR(255),
    statut VARCHAR(30) DEFAULT 'CONFIRMEE',
    CONSTRAINT fk_reservation_utilisateur
        FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_reservation_salle
        FOREIGN KEY (idSalle) REFERENCES Salle(id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
);

-- Données de test : Utilisateurs
INSERT IGNORE INTO Utilisateur (nom, email, motDePasse, role) VALUES
('Admin Principal', 'admin@ensa.ma', 'admin123', 'ADMIN'),
('Zakaria', 'zakariaaithamou0@gmail.com', 'pass123', 'USER'),
('Sara', 'sara@ensa.ma', 'pass123', 'USER');

-- Données de test : Salles
INSERT INTO Salle (nom, type, capacite, disponible)
SELECT * FROM (
    SELECT 'Salle A1' AS nom, 'Cours' AS type, 40 AS capacite, 1 AS disponible
    UNION ALL
    SELECT 'Labo Info 2', 'TP', 25, 1
    UNION ALL
    SELECT 'Salle Réunion', 'Reunion', 15, 1
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM Salle);
