package dao;

import model.Salle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour les opérations CRUD sur les salles.
 */
public class SalleDAO {

    /**
     * Ajoute une nouvelle salle dans la base de données et renseigne son id généré.
     *
     * @param salle salle à insérer
     * @return {@code true} si l'insertion a réussi
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean ajouter(Salle salle) throws SQLException {
        String sql = "INSERT INTO Salle (nom, type, capacite, disponible) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, salle.getNom());
            ps.setString(2, salle.getType());
            ps.setInt(3, salle.getCapacite());
            ps.setBoolean(4, salle.isDisponible());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        salle.setId(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Met à jour une salle existante.
     *
     * @param salle salle contenant les nouvelles valeurs
     * @return {@code true} si une ligne a été modifiée
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean modifier(Salle salle) throws SQLException {
        String sql = "UPDATE Salle SET nom = ?, type = ?, capacite = ?, disponible = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, salle.getNom());
            ps.setString(2, salle.getType());
            ps.setInt(3, salle.getCapacite());
            ps.setBoolean(4, salle.isDisponible());
            ps.setInt(5, salle.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Supprime une salle par son identifiant.
     *
     * @param id identifiant de la salle à supprimer
     * @return {@code true} si la salle a été supprimée
     * @throws SQLException en cas d'erreur SQL
     */
    public boolean supprimer(int id) throws SQLException {
        String sql = "DELETE FROM Salle WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Recherche une salle par son identifiant.
     *
     * @param id identifiant de la salle
     * @return la salle trouvée, ou {@code null} si absente
     * @throws SQLException en cas d'erreur SQL
     */
    public Salle trouverParId(int id) throws SQLException {
        String sql = "SELECT id, nom, type, capacite, disponible FROM Salle WHERE id = ?";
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
     * Retourne la liste de toutes les salles.
     *
     * @return liste des salles
     * @throws SQLException en cas d'erreur SQL
     */
    public List<Salle> listerToutes() throws SQLException {
        String sql = "SELECT id, nom, type, capacite, disponible FROM Salle ORDER BY id";
        List<Salle> salles = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                salles.add(mapRow(rs));
            }
        }
        return salles;
    }

    private Salle mapRow(ResultSet rs) throws SQLException {
        return new Salle(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("type"),
                rs.getInt("capacite"),
                rs.getBoolean("disponible")
        );
    }
}
