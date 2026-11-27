package network;

import dao.ReservationDAO;
import dao.SalleDAO;
import dao.UtilisateurDAO;
import model.Reservation;
import model.Salle;
import model.Utilisateur;
import utils.LogManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReservationServer {

    public static final int PORT = 5000;

    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final SalleDAO salleDAO = new SalleDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final Object reservationLock = new Object();
    private final Object salleLock = new Object();
    private final List<Socket> clientsActifs = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean running;
    private ServerSocket serverSocket;

    public void demarrer() {
        demarrer(PORT);
    }

    public void demarrer(int port) {
        running = true;
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            System.out.println("Serveur multithread démarré sur le port " + port + "...");
            while (running) {
                try {
                    Socket clientSocket = ss.accept();
                    clientsActifs.add(clientSocket);
                    System.out.println("Client connecté : " + clientSocket.getInetAddress().getHostAddress() + ":" + clientSocket.getPort());
                    Thread thread = new Thread(new ClientHandler(clientSocket, this));
                    thread.start();
                } catch (SocketException e) {
                    if (running) {
                        System.err.println("Erreur accept : " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Erreur serveur : " + e.getMessage());
            }
        }
    }

    public void arreter() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        synchronized (clientsActifs) {
            for (Socket s : new ArrayList<>(clientsActifs)) {
                try {
                    if (!s.isClosed()) {
                        s.close();
                    }
                } catch (IOException ignored) {
                }
            }
            clientsActifs.clear();
        }
    }

    public void retirerClient(Socket socket) {
        clientsActifs.remove(socket);
    }

    public Response traiterRequete(Request request) {
        return traiterRequete(request, "Système");
    }

    public Response traiterRequete(Request request, String utilisateur) {
        if (request == null || request.getAction() == null) {
            Response resp = new Response(false, "Action manquante.", null);
            LogManager.enregistrer(utilisateur, "INCONNUE", "ÉCHEC - Action manquante.");
            return resp;
        }

        Response response;
        try {
            switch (request.getAction()) {
                case Request.LOGIN:
                    response = gererLogin(request.getData());
                    if (response.isSuccess() && response.getData() instanceof Utilisateur) {
                        utilisateur = ((Utilisateur) response.getData()).getEmail();
                    }
                    break;
                case Request.GET_SALLES:
                    List<Salle> salles = salleDAO.listerToutes();
                    response = new Response(true, "Liste des salles récupérée.", salles);
                    break;
                case Request.ADD_SALLE:
                    synchronized (salleLock) {
                        response = gererAjoutSalle(request.getData());
                    }
                    break;
                case Request.UPDATE_SALLE:
                    synchronized (salleLock) {
                        response = gererModificationSalle(request.getData());
                    }
                    break;
                case Request.DELETE_SALLE:
                    synchronized (salleLock) {
                        response = gererSuppressionSalle(request.getData());
                    }
                    break;
                case Request.ADD_RESERVATION:
                    synchronized (reservationLock) {
                        response = gererAjoutReservation(request.getData());
                    }
                    break;
                case Request.UPDATE_RESERVATION:
                    synchronized (reservationLock) {
                        response = gererModificationReservation(request.getData());
                    }
                    break;
                case Request.CANCEL_RESERVATION:
                    synchronized (reservationLock) {
                        response = gererAnnulationReservation(request.getData());
                    }
                    break;
                case Request.DELETE_RESERVATION:
                    synchronized (reservationLock) {
                        response = gererSuppressionReservation(request.getData());
                    }
                    break;
                case Request.GET_RESERVATIONS:
                    response = gererConsultationReservations(request.getData());
                    break;
                default:
                    response = new Response(false, "Action inconnue : " + request.getAction(), null);
            }
        } catch (SQLException e) {
            response = new Response(false, "Erreur base de données : " + e.getMessage(), null);
        }

        String resultat = (response.isSuccess() ? "SUCCÈS" : "ÉCHEC") + " - " + response.getMessage();
        LogManager.enregistrer(utilisateur, request.getAction(), resultat);
        return response;
    }

    private Response gererLogin(Object data) throws SQLException {
        if (!(data instanceof String[])) {
            return new Response(false, "Identifiants invalides.", null);
        }
        String[] creds = (String[]) data;
        if (creds.length < 2) {
            return new Response(false, "Email et mot de passe requis.", null);
        }
        Utilisateur user = utilisateurDAO.authentifier(creds[0], creds[1]);
        if (user != null) {
            return new Response(true, "Authentification réussie.", user);
        }
        return new Response(false, "Email ou mot de passe incorrect.", null);
    }

    private Response gererAjoutSalle(Object data) throws SQLException {
        if (!(data instanceof Salle)) {
            return new Response(false, "Objet Salle attendu.", null);
        }
        Salle s = (Salle) data;
        if (salleDAO.ajouter(s)) {
            return new Response(true, "Salle ajoutée avec succès.", s);
        }
        return new Response(false, "Impossible d'ajouter la salle.", null);
    }

    private Response gererModificationSalle(Object data) throws SQLException {
        if (!(data instanceof Salle)) {
            return new Response(false, "Objet Salle attendu.", null);
        }
        Salle s = (Salle) data;
        if (salleDAO.modifier(s)) {
            return new Response(true, "Salle modifiée avec succès.", s);
        }
        return new Response(false, "Salle introuvable.", null);
    }

    private Response gererSuppressionSalle(Object data) throws SQLException {
        if (!(data instanceof Integer)) {
            return new Response(false, "Identifiant de salle attendu.", null);
        }
        if (salleDAO.supprimer((Integer) data)) {
            return new Response(true, "Salle supprimée avec succès.", null);
        }
        return new Response(false, "Salle introuvable.", null);
    }

    private Response gererAjoutReservation(Object data) throws SQLException {
        if (!(data instanceof Reservation)) {
            return new Response(false, "Objet Reservation attendu.", null);
        }
        Reservation r = (Reservation) data;
        boolean ok = reservationDAO.ajouter(r);
        if (ok) {
            return new Response(true, "Réservation ajoutée avec succès.", r);
        }
        return new Response(false, "Salle indisponible : ce créneau est déjà réservé.", null);
    }

    private Response gererModificationReservation(Object data) throws SQLException {
        if (!(data instanceof Reservation)) {
            return new Response(false, "Objet Reservation attendu.", null);
        }
        Reservation r = (Reservation) data;
        boolean ok = reservationDAO.modifier(r);
        if (ok) {
            return new Response(true, "Réservation modifiée avec succès.", r);
        }
        return new Response(false, "Modification impossible : salle indisponible ou réservation introuvable.", null);
    }

    private Response gererAnnulationReservation(Object data) throws SQLException {
        if (!(data instanceof Integer)) {
            return new Response(false, "Identifiant de réservation attendu.", null);
        }
        int id = (Integer) data;
        boolean ok = reservationDAO.annuler(id);
        if (ok) {
            return new Response(true, "Réservation annulée.", null);
        }
        return new Response(false, "Réservation introuvable.", null);
    }

    private Response gererSuppressionReservation(Object data) throws SQLException {
        if (!(data instanceof Integer)) {
            return new Response(false, "Identifiant de réservation attendu.", null);
        }
        if (reservationDAO.supprimer((Integer) data)) {
            return new Response(true, "Réservation supprimée.", null);
        }
        return new Response(false, "Réservation introuvable.", null);
    }

    private Response gererConsultationReservations(Object data) throws SQLException {
        List<Reservation> reservations;
        if (data instanceof Integer) {
            reservations = reservationDAO.listerParUtilisateur((Integer) data);
        } else {
            reservations = reservationDAO.listerToutes();
        }
        return new Response(true, "Liste des réservations récupérée.", reservations);
    }

    public static void main(String[] args) {
        new ReservationServer().demarrer();
    }
}
