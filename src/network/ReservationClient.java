package network;

import model.Reservation;
import model.Salle;
import model.Utilisateur;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ReservationClient implements AutoCloseable {

    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;

    public ReservationClient(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in = new ObjectInputStream(socket.getInputStream());
    }

    public synchronized Response envoyerRequete(Request request) throws IOException, ClassNotFoundException {
        out.writeObject(request);
        out.flush();
        out.reset();
        Object obj = in.readObject();
        if (obj instanceof Response) {
            return (Response) obj;
        }
        return new Response(false, "Réponse invalide du serveur.", null);
    }

    public Response authentifier(String email, String motDePasse) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.LOGIN, new String[]{email, motDePasse}));
    }

    public Response consulterSalles() throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.GET_SALLES, null));
    }

    public Response ajouterSalle(Salle salle) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.ADD_SALLE, salle));
    }

    public Response modifierSalle(Salle salle) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.UPDATE_SALLE, salle));
    }

    public Response supprimerSalle(int idSalle) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.DELETE_SALLE, idSalle));
    }

    public Response ajouterReservation(Reservation reservation) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.ADD_RESERVATION, reservation));
    }

    public Response modifierReservation(Reservation reservation) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.UPDATE_RESERVATION, reservation));
    }

    public Response annulerReservation(int idReservation) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.CANCEL_RESERVATION, idReservation));
    }

    public Response supprimerReservation(int idReservation) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.DELETE_RESERVATION, idReservation));
    }

    public Response consulterReservations() throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.GET_RESERVATIONS, null));
    }

    public Response consulterReservationsUtilisateur(int idUtilisateur) throws IOException, ClassNotFoundException {
        return envoyerRequete(new Request(Request.GET_RESERVATIONS, idUtilisateur));
    }

    @Override
    public void close() throws IOException {
        in.close();
        out.close();
        socket.close();
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        try (ReservationClient client = new ReservationClient("localhost", ReservationServer.PORT)) {
            Response loginResp = client.authentifier("admin@ensa.ma", "admin123");
            System.out.println("Authentification : " + loginResp.isSuccess() + " - " + loginResp.getMessage());
            Utilisateur user = (Utilisateur) loginResp.getData();

            Response sallesResp = client.consulterSalles();
            List<Salle> salles = (List<Salle>) sallesResp.getData();
            System.out.println("Salles (" + salles.size() + ") : " + salles);

            if (user != null && !salles.isEmpty()) {
                Reservation r = new Reservation(
                        user.getId(),
                        salles.get(0).getId(),
                        LocalDate.now().plusDays(2),
                        LocalTime.of(14, 0),
                        LocalTime.of(16, 0),
                        "Test Socket TCP",
                        "CONFIRMEE"
                );

                Response addResp = client.ajouterReservation(r);
                System.out.println("Ajout : " + addResp.isSuccess() + " - " + addResp.getMessage());

                if (addResp.isSuccess()) {
                    Reservation creee = (Reservation) addResp.getData();

                    creee.setMotif("Test Socket TCP modifié");
                    Response updResp = client.modifierReservation(creee);
                    System.out.println("Modification : " + updResp.isSuccess() + " - " + updResp.getMessage());

                    Response listResp = client.consulterReservations();
                    System.out.println("Réservations : " + listResp.getData());

                    Response cancelResp = client.annulerReservation(creee.getId());
                    System.out.println("Annulation : " + cancelResp.isSuccess() + " - " + cancelResp.getMessage());
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erreur client : " + e.getMessage());
        }
    }
}
