package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Classe utilitaire gérant l'ouverture de connexions JDBC vers MySQL (ReservationDB).
 */
public final class DatabaseConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/ReservationDB?characterEncoding=UTF-8";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private DatabaseConnection() {
    }

    /**
     * Ouvre et retourne une nouvelle connexion à la base de données ReservationDB.
     *
     * @return une instance de {@link Connection} active
     * @throws SQLException en cas d'erreur de connexion
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
