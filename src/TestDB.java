import dao.DatabaseConnection;
import dao.ReservationDAO;
import dao.SalleDAO;
import dao.UtilisateurDAO;
import model.Reservation;
import model.Salle;
import model.Utilisateur;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Programme de test pour la Partie 1 (connexion JDBC, authentification, CRUD salles et réservations).
 */
public class TestDB {

    public static void main(String[] args) {
        System.out.println("=== TEST PARTIE 1 : BASE DE DONNÉES ET JDBC ===");

        // 1. Test de la connexion JDBC
        try (Connection conn = DatabaseConnection.getConnection()) {
            System.out.println("[OK] Connexion JDBC réussie : " + !conn.isClosed());
        } catch (SQLException e) {
            System.err.println("[ERREUR] Connexion JDBC impossible : " + e.getMessage());
            return;
        }

        UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
        SalleDAO salleDAO = new SalleDAO();
        ReservationDAO reservationDAO = new ReservationDAO();

        try {
            // 2. Test d'authentification
            Utilisateur userValide = utilisateurDAO.authentifier("admin@ensa.ma", "admin123");
            System.out.println("[OK] Authentification valide : " + userValide);

            Utilisateur userInvalide = utilisateurDAO.authentifier("admin@ensa.ma", "mauvais_mdp");
            System.out.println("[OK] Authentification invalide attendue (null) : " + userInvalide);

            // 3. Affichage des salles disponibles
            List<Salle> salles = salleDAO.listerToutes();
            System.out.println("\n--- Liste des salles ---");
            for (Salle s : salles) {
                System.out.println(s);
            }

            if (userValide == null || salles.isEmpty()) {
                System.out.println("Aucun utilisateur ou salle de test disponible pour tester les réservations.");
                return;
            }

            int idUtilisateur = userValide.getId();
            int idSalle = salles.get(0).getId();
            LocalDate dateTest = LocalDate.now().plusDays(1);

            // 4. Test d'ajout d'une réservation
            Reservation r1 = new Reservation(
                    idUtilisateur,
                    idSalle,
                    dateTest,
                    LocalTime.of(10, 0),
                    LocalTime.of(12, 0),
                    "Réunion projet Java",
                    ReservationDAO.STATUT_CONFIRMEE
            );
            boolean ajout1 = reservationDAO.ajouter(r1);
            System.out.println("\n[TEST] Ajout réservation 1 (10h00-12h00) : " + (ajout1 ? "SUCCÈS (id=" + r1.getId() + ")" : "REFUSÉ"));

            // 5. Test de détection de chevauchement sur la même salle et la même date
            Reservation rConflit = new Reservation(
                    idUtilisateur,
                    idSalle,
                    dateTest,
                    LocalTime.of(11, 0),
                    LocalTime.of(13, 0),
                    "Réunion en conflit",
                    ReservationDAO.STATUT_CONFIRMEE
            );
            boolean ajoutConflit = reservationDAO.ajouter(rConflit);
            System.out.println("[TEST] Ajout réservation chevauchante (11h00-13h00) : "
                    + (ajoutConflit ? "ERREUR (acceptée)" : "BLOQUÉE COMME ATTENDU"));

            // 6. Affichage de toutes les réservations
            System.out.println("\n--- Liste des réservations ---");
            for (Reservation r : reservationDAO.listerToutes()) {
                System.out.println(r);
            }

            // 7. Test modification, annulation et suppression de la réservation de test
            if (ajout1) {
                r1.setMotif("Réunion projet Java (modifiée)");
                boolean modifie = reservationDAO.modifier(r1);
                System.out.println("\n[TEST] Modification réservation : " + modifie);

                boolean annule = reservationDAO.annuler(r1.getId());
                System.out.println("[TEST] Annulation réservation : " + annule);

                boolean supprime = reservationDAO.supprimer(r1.getId());
                System.out.println("[TEST] Suppression réservation de test : " + supprime);
            }

        } catch (SQLException e) {
            System.err.println("[ERREUR SQL] " + e.getMessage());
            e.printStackTrace();
        }
    }
}
