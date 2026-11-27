package utils;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class LogManager {

    private static final String LOG_FILE = "logs.txt";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LogManager() {
    }

    public static synchronized void enregistrer(String utilisateur, String operation, String resultat) {
        String date = LocalDateTime.now().format(FORMATTER);
        String user = (utilisateur == null || utilisateur.isBlank()) ? "Anonyme" : utilisateur;
        String ligne = String.format("[%s] | Utilisateur: %s | Opération: %s | Résultat: %s",
                date, user, operation, resultat);

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(LOG_FILE, true), StandardCharsets.UTF_8))) {
            writer.write(ligne);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Erreur d'écriture dans logs.txt : " + e.getMessage());
        }
    }
}
