package utils;

import model.Reservation;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ReservationFileManager {

    private ReservationFileManager() {
    }

    public static void exporterCSV(List<Reservation> reservations, File fichier) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(fichier), StandardCharsets.UTF_8))) {
            writer.write("id,idUtilisateur,idSalle,date,heureDebut,heureFin,motif,statut");
            writer.newLine();
            for (Reservation r : reservations) {
                writer.write(String.format("%d,%d,%d,%s,%s,%s,%s,%s",
                        r.getId(),
                        r.getIdUtilisateur(),
                        r.getIdSalle(),
                        r.getDate(),
                        r.getHeureDebut(),
                        r.getHeureFin(),
                        escapeCsv(r.getMotif()),
                        escapeCsv(r.getStatut())));
                writer.newLine();
            }
        }
    }

    public static void sauvegarderBinaire(List<Reservation> reservations, File fichier) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(fichier))) {
            oos.writeObject(new ArrayList<>(reservations));
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Reservation> chargerBinaire(File fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(fichier))) {
            Object obj = ois.readObject();
            if (obj instanceof List) {
                return (List<Reservation>) obj;
            }
            return new ArrayList<>();
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
