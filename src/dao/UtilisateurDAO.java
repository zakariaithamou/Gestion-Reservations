package dao;

import model.Utilisateur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO pour la gestion des utilisateurs et l'authentification.
 */
public class UtilisateurDAO {

    /**
     * Authentifie un utilisateur à partir de son email et de son mot de passe.
     *
     * @param email      email de l'utilisateur
     * @param motDePasse mot de passe de l'utilisateur
     * @return l'objet {@link Utilisateur} correspondant, ou {@code null} si les identifiants sont invalides
     * @throws SQLException en cas d'erreur SQL
     */
    public Utilisateur authentifier(String email, String motDePasse) throws SQLException {
        String sql = "SELECT id, nom, email, motDePasse, role FROM Utilisateur WHERE email = ? AND motDePasse = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, motDePasse);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Recherche un utilisateur par son identifiant.
     *
     * @param id identifiant de l'utilisateur
     * @return l'utilisateur trouvé, ou {@code null} s'il n'existe pas
     * @throws SQLException en cas d'erreur SQL
     */
    public Utilisateur trouverParId(int id) throws SQLException {
        String sql = "SELECT id, nom, email, motDePasse, role FROM Utilisateur WHERE id = ?";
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
     * Retourne la liste de tous les utilisateurs enregistrés.
     *
     * @return liste des utilisateurs
     * @throws SQLException en cas d'erreur SQL
     */
    public List<Utilisateur> listerTous() throws SQLException {
        String sql = "SELECT id, nom, email, motDePasse, role FROM Utilisateur ORDER BY id";
        List<Utilisateur> utilisateurs = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                utilisateurs.add(mapRow(rs));
            }
        }
        return utilisateurs;
    }

    private Utilisateur mapRow(ResultSet rs) throws SQLException {
        return new Utilisateur(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("email"),
                rs.getString("motDePasse"),
                rs.getString("role")
        );
    }
}
