CREATE DATABASE IF NOT EXISTS `ReservationDB` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `ReservationDB`;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `Reservation`;
DROP TABLE IF EXISTS `Salle`;
DROP TABLE IF EXISTS `Utilisateur`;

CREATE TABLE `Utilisateur` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `nom` varchar(100) NOT NULL,
  `email` varchar(100) NOT NULL,
  `motDePasse` varchar(255) NOT NULL,
  `role` varchar(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO `Utilisateur` (`id`, `nom`, `email`, `motDePasse`, `role`) VALUES (1, 'Admin Principal', 'admin@ensa.ma', 'admin123', 'ADMIN');
INSERT INTO `Utilisateur` (`id`, `nom`, `email`, `motDePasse`, `role`) VALUES (2, 'Zakaria', 'zakariaaithamou0@gmail.com', 'pass123', 'USER');
INSERT INTO `Utilisateur` (`id`, `nom`, `email`, `motDePasse`, `role`) VALUES (3, 'Sara', 'sara@ensa.ma', 'pass123', 'USER');

CREATE TABLE `Salle` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `nom` varchar(100) NOT NULL,
  `type` varchar(50) NOT NULL,
  `capacite` int(11) NOT NULL,
  `disponible` tinyint(1) DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO `Salle` (`id`, `nom`, `type`, `capacite`, `disponible`) VALUES (1, 'Salle A1', 'Cours', 40, 1);
INSERT INTO `Salle` (`id`, `nom`, `type`, `capacite`, `disponible`) VALUES (2, 'Labo Info 2', 'TP', 25, 1);
INSERT INTO `Salle` (`id`, `nom`, `type`, `capacite`, `disponible`) VALUES (3, 'Salle Réunion', 'Reunion', 15, 1);

CREATE TABLE `Reservation` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `idUtilisateur` int(11) NOT NULL,
  `idSalle` int(11) NOT NULL,
  `date` date NOT NULL,
  `heureDebut` time NOT NULL,
  `heureFin` time NOT NULL,
  `motif` varchar(255) DEFAULT NULL,
  `statut` varchar(30) DEFAULT 'CONFIRMEE',
  PRIMARY KEY (`id`),
  KEY `idUtilisateur` (`idUtilisateur`),
  KEY `idSalle` (`idSalle`),
  CONSTRAINT `reservation_ibfk_1` FOREIGN KEY (`idUtilisateur`) REFERENCES `Utilisateur` (`id`) ON DELETE CASCADE,
  CONSTRAINT `reservation_ibfk_2` FOREIGN KEY (`idSalle`) REFERENCES `Salle` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO `Reservation` (`id`, `idUtilisateur`, `idSalle`, `date`, `heureDebut`, `heureFin`, `motif`, `statut`) VALUES (2, 1, 1, '2026-11-29', '14:00:00', '16:00:00', 'Test Socket TCP modifié', 'ANNULEE');

SET FOREIGN_KEY_CHECKS = 1;
