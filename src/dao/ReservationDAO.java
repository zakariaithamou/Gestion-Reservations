package dao;

import model.Reservation;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour les opérations CRUD sur les réservations, avec vérification SQL des conflits horaires.
 */
public class ReservationDAO {

    public static final String STATUT_CONFIRMEE = "CONFIRMEE";
    public static final String STATUT_ANNULEE = "ANNULEE";

    /**
     * Ajoute une réservation si le créneau horaire est valide et sans chevauchement avec une
     * réservation active (statut différent de 'ANNULEE') pour la même salle et la même date.
     *
     * @param reservation réservation à enregistrer
     * @return {@code true} si la réservation est créée, {@code false} si un conflit existe ou si les horaires sont invalides
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean ajouter(Reservation reservation) throws SQLException {
        if (!isCreneauValide(reservation)) {
            return false;
        }

        String statut = (reservation.getStatut() == null || reservation.getStatut().isBlank())
                ? STATUT_CONFIRMEE
                : reservation.getStatut();

        String insertSql = "INSERT INTO Reservation "
                + "(idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Vérification atomique du chevauchement dans la transaction
                if (existeChevauchement(conn, reservation.getIdSalle(), reservation.getDate(),
                        reservation.getHeureDebut(), reservation.getHeureFin(), null)) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, reservation.getIdUtilisateur());
                    ps.setInt(2, reservation.getIdSalle());
                    ps.setDate(3, Date.valueOf(reservation.getDate()));
                    ps.setTime(4, Time.valueOf(reservation.getHeureDebut()));
                    ps.setTime(5, Time.valueOf(reservation.getHeureFin()));
                    ps.setString(6, reservation.getMotif());
                    ps.setString(7, statut);

                    int rows = ps.executeUpdate();
                    if (rows > 0) {
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                reservation.setId(keys.getInt(1));
                            }
                        }
                        reservation.setStatut(statut);
                        conn.commit();
                        return true;
                    }
                }
                conn.rollback();
                return false;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Modifie une réservation existante après vérification d'absence de chevauchement
     * (sauf si le nouveau statut est 'ANNULEE').
     *
     * @param reservation réservation mise à jour
     * @return {@code true} si la modification a réussi, {@code false} en cas de conflit ou ligne introuvable
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean modifier(Reservation reservation) throws SQLException {
        if (!isCreneauValide(reservation)) {
            return false;
        }

        String updateSql = "UPDATE Reservation "
                + "SET idUtilisateur = ?, idSalle = ?, date = ?, heureDebut = ?, heureFin = ?, motif = ?, statut = ? "
                + "WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                boolean estAnnulee = STATUT_ANNULEE.equalsIgnoreCase(reservation.getStatut());
                if (!estAnnulee && existeChevauchement(conn, reservation.getIdSalle(), reservation.getDate(),
                        reservation.getHeureDebut(), reservation.getHeureFin(), reservation.getId())) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, reservation.getIdUtilisateur());
                    ps.setInt(2, reservation.getIdSalle());
                    ps.setDate(3, Date.valueOf(reservation.getDate()));
                    ps.setTime(4, Time.valueOf(reservation.getHeureDebut()));
                    ps.setTime(5, Time.valueOf(reservation.getHeureFin()));
                    ps.setString(6, reservation.getMotif());
                    ps.setString(7, reservation.getStatut());
                    ps.setInt(8, reservation.getId());

                    boolean updated = ps.executeUpdate() > 0;
                    conn.commit();
                    return updated;
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Annule une réservation en passant son statut à 'ANNULEE'.
     *
     * @param id identifiant de la réservation
     * @return {@code true} si la réservation a été annulée
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean annuler(int id) throws SQLException {
        String sql = "UPDATE Reservation SET statut = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, STATUT_ANNULEE);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Supprime définitivement une réservation de la base de données.
     *
     * @param id identifiant de la réservation
     * @return {@code true} si une ligne a été supprimée
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM Reservation WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Recherche une réservation par son identifiant.
     *
     * @param id identifiant de la réservation
     * @return la réservation correspondante, ou {@code null} si absente
     * @throws SQLException en cas d'erreur SQL
     */
    public Reservation trouverParId(int id) throws SQLException {
        String sql = "SELECT id, idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut "
                + "FROM Reservation WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Retourne toutes les réservations triées par date et heure de début.
     *
     * @return liste des réservations
     * @throws SQLException en cas d'erreur SQL
     */
    public List<Reservation> listerToutes() throws SQLException {
        String sql = "SELECT id, idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut "
                + "FROM Reservation ORDER BY date, heureDebut";
        List<Reservation> reservations = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                reservations.add(mapRow(rs));
            }
        }
        return reservations;
    }

    /**
     * Retourne les réservations d'un utilisateur donné.
     *
     * @param idUtilisateur identifiant de l'utilisateur
     * @return liste des réservations de cet utilisateur
     * @throws SQLException en cas d'erreur SQL
     */
    public List<Reservation> listerParUtilisateur(int idUtilisateur) throws SQLException {
        String sql = "SELECT id, idUtilisateur, idSalle, date, heureDebut, heureFin, motif, statut "
                + "FROM Reservation WHERE idUtilisateur = ? ORDER BY date, heureDebut";
        List<Reservation> reservations = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    reservations.add(mapRow(rs));
                }
            }
        }
        return reservations;
    }

    private boolean isCreneauValide(Reservation reservation) {
        return reservation != null
                && reservation.getDate() != null
                && reservation.getHeureDebut() != null
                && reservation.getHeureFin() != null
                && reservation.getHeureDebut().isBefore(reservation.getHeureFin());
    }

    private boolean existeChevauchement(Connection conn, int idSalle, LocalDate date,
                                        LocalTime nouvelleHeureDebut, LocalTime nouvelleHeureFin,
                                        Integer idReservationExclue) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM Reservation "
                        + "WHERE idSalle = ? AND date = ? "
                        + "AND heureDebut < ? AND heureFin > ? "
                        + "AND statut <> ? "
        );
        if (idReservationExclue != null) {
            sql.append("AND id <> ? ");
        }
        sql.append("FOR UPDATE");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, idSalle);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(nouvelleHeureFin));
            ps.setTime(4, Time.valueOf(nouvelleHeureDebut));
            ps.setString(5, STATUT_ANNULEE);
            if (idReservationExclue != null) {
                ps.setInt(6, idReservationExclue);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getInt("id"),
                rs.getInt("idUtilisateur"),
                rs.getInt("idSalle"),
                rs.getDate("date").toLocalDate(),
                rs.getTime("heureDebut").toLocalTime(),
                rs.getTime("heureFin").toLocalTime(),
                rs.getString("motif"),
                rs.getString("statut")
        );
    }
}
