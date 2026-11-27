package ui;

import model.Utilisateur;
import network.ReservationClient;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

public class MainFrame extends JFrame {

    private final ReservationClient client;
    private final DashboardPanel dashboardPanel;
    private final ReservationPanel reservationPanel;

    public MainFrame(ReservationClient client, Utilisateur utilisateur) {
        this.client = client;

        setTitle("Gestion des Réservations - " + utilisateur.getNom() + " (" + utilisateur.getRole() + ")");
        setSize(950, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel welcomeLabel = new JLabel("Connecté : " + utilisateur.getNom() + " [" + utilisateur.getRole() + "]");
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        headerPanel.add(welcomeLabel, BorderLayout.WEST);

        JButton logoutButton = new JButton("Déconnexion");
        logoutButton.addActionListener(e -> deconnecter());
        headerPanel.add(logoutButton, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        dashboardPanel = new DashboardPanel(client);
        reservationPanel = new ReservationPanel(client, utilisateur, dashboardPanel::rafraichir);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Tableau de bord", dashboardPanel);
        tabbedPane.addTab("Réservations", reservationPanel);

        if ("ADMIN".equalsIgnoreCase(utilisateur.getRole())) {
            SalleAdminPanel salleAdminPanel = new SalleAdminPanel(client, () -> {
                dashboardPanel.rafraichir();
                reservationPanel.chargerDonnees();
            });
            tabbedPane.addTab("Administration Salles", salleAdminPanel);
        }

        add(tabbedPane, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                fermerClient();
            }
        });
    }

    private void deconnecter() {
        fermerClient();
        new LoginFrame().setVisible(true);
        dispose();
    }

    private void fermerClient() {
        try {
            client.close();
        } catch (IOException ignored) {
        }
    }
}
