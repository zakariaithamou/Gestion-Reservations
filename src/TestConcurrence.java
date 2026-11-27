import dao.ReservationDAO;
import model.Reservation;
import model.Utilisateur;
import network.ReservationClient;
import network.ReservationServer;
import network.Response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class TestConcurrence {

    public static void main(String[] args) throws InterruptedException {
        LocalDate dateTest = LocalDate.now().plusDays(5);
        CountDownLatch startSignal = new CountDownLatch(1);
        CountDownLatch doneSignal = new CountDownLatch(3);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger createdId = new AtomicInteger(-1);

        Runnable tacheClient1 = () -> {
            try (ReservationClient client = new ReservationClient("localhost", ReservationServer.PORT)) {
                Response auth = client.authentifier("zakariaaithamou0@gmail.com", "pass123");
                Utilisateur u = (Utilisateur) auth.getData();
                startSignal.await();
                Reservation r = new Reservation(u.getId(), 1, dateTest, LocalTime.of(9, 0), LocalTime.of(11, 0), "Client 1", "CONFIRMEE");
                Response resp = client.ajouterReservation(r);
                System.out.println("Client 1 -> " + resp.isSuccess() + " : " + resp.getMessage());
                if (resp.isSuccess()) {
                    successCount.incrementAndGet();
                    createdId.set(((Reservation) resp.getData()).getId());
                }
            } catch (Exception e) {
                System.err.println("Client 1 erreur : " + e.getMessage());
            } finally {
                doneSignal.countDown();
            }
        };

        Runnable tacheClient2 = () -> {
            try (ReservationClient client = new ReservationClient("localhost", ReservationServer.PORT)) {
                Response auth = client.authentifier("sara@ensa.ma", "pass123");
                Utilisateur u = (Utilisateur) auth.getData();
                startSignal.await();
                Reservation r = new Reservation(u.getId(), 1, dateTest, LocalTime.of(10, 0), LocalTime.of(12, 0), "Client 2", "CONFIRMEE");
                Response resp = client.ajouterReservation(r);
                System.out.println("Client 2 -> " + resp.isSuccess() + " : " + resp.getMessage());
                if (resp.isSuccess()) {
                    successCount.incrementAndGet();
                    createdId.set(((Reservation) resp.getData()).getId());
                }
            } catch (Exception e) {
                System.err.println("Client 2 erreur : " + e.getMessage());
            } finally {
                doneSignal.countDown();
            }
        };

        Runnable tacheClient3 = () -> {
            try (ReservationClient client = new ReservationClient("localhost", ReservationServer.PORT)) {
                client.authentifier("admin@ensa.ma", "admin123");
                startSignal.await();
                Response salles = client.consulterSalles();
                System.out.println("Client 3 (consultation simultanée) -> " + salles.isSuccess() + " : " + salles.getMessage());
            } catch (Exception e) {
                System.err.println("Client 3 erreur : " + e.getMessage());
            } finally {
                doneSignal.countDown();
            }
        };

        new Thread(tacheClient1).start();
        new Thread(tacheClient2).start();
        new Thread(tacheClient3).start();

        Thread.sleep(300);
        startSignal.countDown();
        doneSignal.await();

        System.out.println("Nombre de réservations concurrentes acceptées : " + successCount.get() + " (attendu : 1)");

        if (createdId.get() > 0) {
            try {
                new ReservationDAO().supprimer(createdId.get());
            } catch (Exception e) {
                System.err.println("Erreur nettoyage : " + e.getMessage());
            }
        }
    }
}
