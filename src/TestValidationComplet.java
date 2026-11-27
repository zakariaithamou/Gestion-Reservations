import model.Reservation;
import model.Salle;
import model.Utilisateur;
import network.ReservationClient;
import network.ReservationServer;
import network.Response;
import utils.ReservationFileManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class TestValidationComplet {

    private static final int TEST_PORT = 5050;

    public static void main(String[] args) throws Exception {
        ReservationServer server = new ReservationServer();
        Thread serverThread = new Thread(() -> server.demarrer(TEST_PORT));
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(500);

        System.out.println("=== PARTIE 6 : TESTS ET VALIDATION ===");

        try {
            testerAuthentificationEtCRUD();
            testerTroisClientsSimultanes();
            testerReservationsConcurrentes();
            testerFichiersEtExportCSV();
            testerPerteConnexion(server);
            System.out.println("\n=== TOUS LES TESTS ONT RÉUSSI ===");
        } finally {
            server.arreter();
        }
    }

    @SuppressWarnings("unchecked")
    private static void testerAuthentificationEtCRUD() throws Exception {
        System.out.println("\n[1] Test authentification et opérations CRUD...");
        try (ReservationClient client = new ReservationClient("localhost", TEST_PORT)) {
            Response badAuth = client.authentifier("admin@ensa.ma", "faux");
            verifier(!badAuth.isSuccess(), "Authentification invalide doit échouer");

            Response okAuth = client.authentifier("admin@ensa.ma", "admin123");
            verifier(okAuth.isSuccess() && okAuth.getData() instanceof Utilisateur, "Authentification valide");
            Utilisateur admin = (Utilisateur) okAuth.getData();

            Salle nouvelleSalle = new Salle("Salle Test Validation", "TD", 30, true);
            Response addSalle = client.ajouterSalle(nouvelleSalle);
            verifier(addSalle.isSuccess(), "Ajout salle");
            Salle salleCreee = (Salle) addSalle.getData();

            salleCreee.setCapacite(35);
            Response updSalle = client.modifierSalle(salleCreee);
            verifier(updSalle.isSuccess(), "Modification salle");

            Response listSalles = client.consulterSalles();
            verifier(listSalles.isSuccess() && !((List<Salle>) listSalles.getData()).isEmpty(), "Consultation salles");

            Reservation r = new Reservation(
                    admin.getId(),
                    salleCreee.getId(),
                    LocalDate.now().plusDays(10),
                    LocalTime.of(8, 30),
                    LocalTime.of(10, 30),
                    "Test CRUD",
                    "CONFIRMEE"
            );
            Response addRes = client.ajouterReservation(r);
            verifier(addRes.isSuccess(), "Ajout réservation");
            Reservation resCreee = (Reservation) addRes.getData();

            resCreee.setMotif("Test CRUD modifié");
            verifier(client.modifierReservation(resCreee).isSuccess(), "Modification réservation");
            verifier(client.consulterReservations().isSuccess(), "Consultation réservations");
            verifier(client.annulerReservation(resCreee.getId()).isSuccess(), "Annulation réservation");
            verifier(client.supprimerReservation(resCreee.getId()).isSuccess(), "Suppression réservation");
            verifier(client.supprimerSalle(salleCreee.getId()).isSuccess(), "Suppression salle");

            System.out.println(" -> [OK] Authentification et CRUD validés.");
        }
    }

    private static void testerTroisClientsSimultanes() throws Exception {
        System.out.println("\n[2] Test connexion simultanée de 3 clients...");
        CountDownLatch ready = new CountDownLatch(3);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(3);
        AtomicInteger okCount = new AtomicInteger(0);

        String[][] comptes = {
                {"admin@ensa.ma", "admin123"},
                {"zakariaaithamou0@gmail.com", "pass123"},
                {"sara@ensa.ma", "pass123"}
        };

        for (String[] compte : comptes) {
            new Thread(() -> {
                try (ReservationClient c = new ReservationClient("localhost", TEST_PORT)) {
                    ready.countDown();
                    go.await();
                    Response r1 = c.authentifier(compte[0], compte[1]);
                    Response r2 = c.consulterSalles();
                    if (r1.isSuccess() && r2.isSuccess()) {
                        okCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    System.err.println("Erreur client simultané : " + e.getMessage());
                } finally {
                    done.countDown();
                }
            }).start();
        }

        ready.await();
        go.countDown();
        done.await();

        verifier(okCount.get() == 3, "Les 3 clients doivent réussir simultanément (obtenu: " + okCount.get() + ")");
        System.out.println(" -> [OK] 3 clients connectés et traités simultanément.");
    }

    private static void testerReservationsConcurrentes() throws Exception {
        System.out.println("\n[3] Test réservations concurrentes sur créneau chevauchant...");
        LocalDate date = LocalDate.now().plusDays(15);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger accepted = new AtomicInteger(0);
        AtomicInteger rejected = new AtomicInteger(0);
        AtomicInteger createdId = new AtomicInteger(-1);

        Runnable c1 = () -> executerReservationConcurrente("zakariaaithamou0@gmail.com", "pass123", date,
                LocalTime.of(14, 0), LocalTime.of(16, 0), ready, go, done, accepted, rejected, createdId);
        Runnable c2 = () -> executerReservationConcurrente("sara@ensa.ma", "pass123", date,
                LocalTime.of(15, 0), LocalTime.of(17, 0), ready, go, done, accepted, rejected, createdId);

        new Thread(c1).start();
        new Thread(c2).start();

        ready.await();
        go.countDown();
        done.await();

        if (createdId.get() > 0) {
            try (ReservationClient cleanup = new ReservationClient("localhost", TEST_PORT)) {
                cleanup.supprimerReservation(createdId.get());
            }
        }

        verifier(accepted.get() == 1 && rejected.get() == 1,
                "1 seule réservation acceptée et 1 refusée attendues (acceptées=" + accepted.get() + ", refusées=" + rejected.get() + ")");
        System.out.println(" -> [OK] Conflit concurrent maîtrisé (1 acceptée, 1 refusée).");
    }

    private static void executerReservationConcurrente(String email, String mdp, LocalDate date,
                                                       LocalTime debut, LocalTime fin,
                                                       CountDownLatch ready, CountDownLatch go, CountDownLatch done,
                                                       AtomicInteger accepted, AtomicInteger rejected, AtomicInteger createdId) {
        try (ReservationClient client = new ReservationClient("localhost", TEST_PORT)) {
            Utilisateur u = (Utilisateur) client.authentifier(email, mdp).getData();
            ready.countDown();
            go.await();
            Reservation r = new Reservation(u.getId(), 1, date, debut, fin, "Concurrence", "CONFIRMEE");
            Response resp = client.ajouterReservation(r);
            if (resp.isSuccess()) {
                accepted.incrementAndGet();
                createdId.set(((Reservation) resp.getData()).getId());
            } else {
                rejected.incrementAndGet();
            }
        } catch (Exception e) {
            System.err.println("Erreur concurrence : " + e.getMessage());
        } finally {
            done.countDown();
        }
    }

    @SuppressWarnings("unchecked")
    private static void testerFichiersEtExportCSV() throws Exception {
        System.out.println("\n[4] Test génération logs.txt, export CSV et sérialisation binaire...");
        File logsFile = new File("logs.txt");
        verifier(logsFile.exists() && logsFile.length() > 0, "logs.txt doit exister et être non vide");

        List<Reservation> reservations;
        try (ReservationClient client = new ReservationClient("localhost", TEST_PORT)) {
            Reservation temp = new Reservation(1, 1, LocalDate.now().plusDays(20),
                    LocalTime.of(10, 0), LocalTime.of(12, 0), "Test Export", "CONFIRMEE");
            Response add = client.ajouterReservation(temp);
            verifier(add.isSuccess(), "Création réservation pour export");
            Reservation saved = (Reservation) add.getData();

            reservations = (List<Reservation>) client.consulterReservations().getData();

            File csv = new File("test_validation.csv");
            File bin = new File("test_validation.dat");
            try {
                ReservationFileManager.exporterCSV(reservations, csv);
                verifier(csv.exists() && Files.readString(csv.toPath()).contains("Test Export"), "Contenu CSV valide");

                ReservationFileManager.sauvegarderBinaire(reservations, bin);
                List<Reservation> relues = ReservationFileManager.chargerBinaire(bin);
                verifier(relues.size() == reservations.size(), "Désérialisation binaire fidèle");
            } finally {
                csv.delete();
                bin.delete();
                client.supprimerReservation(saved.getId());
            }
        }

        System.out.println(" -> [OK] logs.txt, CSV et sérialisation binaire vérifiés.");
    }

    private static void testerPerteConnexion(ReservationServer server) throws Exception {
        System.out.println("\n[5] Test comportement client en cas de perte de connexion serveur...");
        ReservationClient client = new ReservationClient("localhost", TEST_PORT);
        verifier(client.consulterSalles().isSuccess(), "Requête initiale avant coupure réussie");

        server.arreter();
        Thread.sleep(200);

        boolean perteDetectee = false;
        try {
            client.consulterSalles();
        } catch (IOException e) {
            perteDetectee = true;
            System.out.println(" -> Perte de connexion détectée proprement : " + e.getClass().getSimpleName() + " (" + e.getMessage() + ")");
        } finally {
            try {
                client.close();
            } catch (IOException ignored) {
            }
        }
        verifier(perteDetectee, "Le client doit lever IOException lors de la perte du serveur");

        boolean reconnexionRefusee = false;
        try (ReservationClient clientHorsLigne = new ReservationClient("localhost", TEST_PORT)) {
            clientHorsLigne.consulterSalles();
        } catch (IOException e) {
            reconnexionRefusee = true;
            System.out.println(" -> Connexion sur serveur arrêté refusée proprement : " + e.getMessage());
        }
        verifier(reconnexionRefusee, "Une nouvelle connexion sur serveur arrêté doit échouer proprement");
        System.out.println(" -> [OK] Gestion de perte de connexion validée.");
    }

    private static void verifier(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("ÉCHEC VALIDATION : " + message);
        }
    }
}
