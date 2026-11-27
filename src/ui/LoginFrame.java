package ui;

import model.Utilisateur;
import network.ReservationClient;
import network.ReservationServer;
import network.Response;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class LoginFrame extends JFrame {

    private final JTextField emailField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JButton loginButton = new JButton("Se connecter");

    public LoginFrame() {
        setTitle("Gestion des Réservations ENSA Safi - Connexion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(620, 330);
        setMinimumSize(new Dimension(560, 300));

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));

        JLabel titleLabel = new JLabel("Connexion à l'application - Réservation de salles ENSA Safi", JLabel.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        Font labelFont = new Font("SansSerif", Font.PLAIN, 14);
        Font fieldFont = new Font("SansSerif", Font.PLAIN, 14);

        JLabel emailLabel = new JLabel("Email :");
        emailLabel.setFont(labelFont);
        emailField.setFont(fieldFont);
        emailField.setPreferredSize(new Dimension(240, 32));
        emailField.setMinimumSize(new Dimension(240, 32));

        JLabel passwordLabel = new JLabel("Mot de passe :");
        passwordLabel.setFont(labelFont);
        passwordField.setFont(fieldFont);
        passwordField.setPreferredSize(new Dimension(240, 32));
        passwordField.setMinimumSize(new Dimension(240, 32));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(emailLabel, gbc);

        gbc.gridx = 1;
        formPanel.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(passwordLabel, gbc);

        gbc.gridx = 1;
        formPanel.add(passwordField, gbc);

        loginButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        loginButton.setPreferredSize(new Dimension(160, 38));

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(18, 8, 8, 8);
        formPanel.add(loginButton, gbc);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        loginButton.addActionListener(e -> seConnecter());
        getRootPane().setDefaultButton(loginButton);

        setContentPane(mainPanel);
        setLocationRelativeTo(null);
    }

    private void seConnecter() {
        String email = emailField.getText().trim();
        String motDePasse = new String(passwordField.getPassword());

        if (email.isEmpty() || motDePasse.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez remplir l'email et le mot de passe.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        loginButton.setEnabled(false);

        SwingWorkerHelper.executer(
                this,
                () -> {
                    ReservationClient client = new ReservationClient("localhost", ReservationServer.PORT);
                    Response resp = client.authentifier(email, motDePasse);
                    if (!resp.isSuccess()) {
                        client.close();
                    }
                    return new Object[]{client, resp};
                },
                res -> {
                    ReservationClient client = (ReservationClient) res[0];
                    Response resp = (Response) res[1];
                    if (resp.isSuccess() && resp.getData() instanceof Utilisateur) {
                        Utilisateur user = (Utilisateur) resp.getData();
                        MainFrame mainFrame = new MainFrame(client, user);
                        mainFrame.setVisible(true);
                        dispose();
                    } else {
                        JOptionPane.showMessageDialog(this, resp.getMessage(), "Échec d'authentification", JOptionPane.ERROR_MESSAGE);
                    }
                },
                () -> loginButton.setEnabled(true)
        );
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
