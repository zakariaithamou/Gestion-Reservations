package ui;

import model.Reservation;
import model.Salle;
import network.ReservationClient;
import network.Response;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

public class DashboardPanel extends JPanel {

    private final ReservationClient client;
    private final JLabel totalSallesLabel = creerValeurLabel();
    private final JLabel sallesDispoLabel = creerValeurLabel();
    private final JLabel totalReservationsLabel = creerValeurLabel();
    private final JLabel reservationsConfirmeesLabel = creerValeurLabel();
    private final JLabel reservationsAnnuleesLabel = creerValeurLabel();
    private final JButton refreshButton = new JButton("Rafraîchir les statistiques");

    public DashboardPanel(ReservationClient client) {
        this.client = client;
        setLayout(new BorderLayout(15, 15));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("Tableau de bord - Statistiques", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel cardsPanel = new JPanel(new GridLayout(2, 3, 15, 15));
        cardsPanel.add(creerCarte("Total des salles", totalSallesLabel, new Color(52, 152, 219)));
        cardsPanel.add(creerCarte("Salles disponibles", sallesDispoLabel, new Color(46, 204, 113)));
        cardsPanel.add(creerCarte("Total des réservations", totalReservationsLabel, new Color(155, 89, 182)));
        cardsPanel.add(creerCarte("Réservations confirmées", reservationsConfirmeesLabel, new Color(39, 174, 96)));
        cardsPanel.add(creerCarte("Réservations annulées", reservationsAnnuleesLabel, new Color(231, 76, 60)));

        add(cardsPanel, BorderLayout.CENTER);

        JPanel southPanel = new JPanel();
        refreshButton.addActionListener(e -> rafraichir());
        southPanel.add(refreshButton);
        add(southPanel, BorderLayout.SOUTH);

        rafraichir();
    }

    private JLabel creerValeurLabel() {
        JLabel label = new JLabel("0", SwingConstants.CENTER);
        label.setFont(new Font("SansSerif", Font.BOLD, 28));
        return label;
    }

    private JPanel creerCarte(String titre, JLabel valeurLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(5, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 2),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        JLabel titleLabel = new JLabel(titre, SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        valeurLabel.setForeground(accent);
        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valeurLabel, BorderLayout.CENTER);
        return card;
    }

    @SuppressWarnings("unchecked")
    public void rafraichir() {
        refreshButton.setEnabled(false);
        SwingWorkerHelper.executer(
                this,
                () -> {
                    Response sallesResp = client.consulterSalles();
                    Response resResp = client.consulterReservations();
                    return new Response[]{sallesResp, resResp};
                },
                res -> {
                    if (res[0].isSuccess() && res[0].getData() instanceof List) {
                        List<Salle> salles = (List<Salle>) res[0].getData();
                        long dispo = salles.stream().filter(Salle::isDisponible).count();
                        totalSallesLabel.setText(String.valueOf(salles.size()));
                        sallesDispoLabel.setText(String.valueOf(dispo));
                    }
                    if (res[1].isSuccess() && res[1].getData() instanceof List) {
                        List<Reservation> reservations = (List<Reservation>) res[1].getData();
                        long confirmees = reservations.stream()
                                .filter(r -> "CONFIRMEE".equalsIgnoreCase(r.getStatut()))
                                .count();
                        long annulees = reservations.stream()
                                .filter(r -> "ANNULEE".equalsIgnoreCase(r.getStatut()))
                                .count();
                        totalReservationsLabel.setText(String.valueOf(reservations.size()));
                        reservationsConfirmeesLabel.setText(String.valueOf(confirmees));
                        reservationsAnnuleesLabel.setText(String.valueOf(annulees));
                    }
                },
                () -> refreshButton.setEnabled(true)
        );
    }
}
