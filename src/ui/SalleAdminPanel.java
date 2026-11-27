package ui;

import model.Salle;
import network.ReservationClient;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public class SalleAdminPanel extends JPanel {

    private final ReservationClient client;
    private final Runnable onDataChanged;

    private final JTextField nomField = new JTextField(15);
    private final JTextField typeField = new JTextField(15);
    private final JTextField capaciteField = new JTextField(6);
    private final JCheckBox disponibleCheck = new JCheckBox("Disponible", true);

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Salle> salles = new ArrayList<>();
    private int selectedSalleId = -1;

    public SalleAdminPanel(ReservationClient client, Runnable onDataChanged) {
        this.client = client;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshBtn = new JButton("Rafraîchir");
        refreshBtn.addActionListener(e -> chargerSalles());
        topPanel.add(refreshBtn);
        add(topPanel, BorderLayout.NORTH);

        String[] colonnes = {"ID", "Nom", "Type", "Capacité", "Disponible"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(5, 5));
        southPanel.setBorder(BorderFactory.createTitledBorder("Administration des salles"));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(new JLabel("Nom :"), gbc);
        gbc.gridx = 1; formPanel.add(nomField, gbc);
        gbc.gridx = 2; formPanel.add(new JLabel("Type :"), gbc);
        gbc.gridx = 3; formPanel.add(typeField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(new JLabel("Capacité :"), gbc);
        gbc.gridx = 1; formPanel.add(capaciteField, gbc);
        gbc.gridx = 2; formPanel.add(new JLabel("Statut :"), gbc);
        gbc.gridx = 3; formPanel.add(disponibleCheck, gbc);

        southPanel.add(formPanel, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        JButton addBtn = new JButton("Ajouter");
        JButton updateBtn = new JButton("Modifier");
        JButton deleteBtn = new JButton("Supprimer");
        JButton clearBtn = new JButton("Vider");

        btnPanel.add(addBtn);
        btnPanel.add(updateBtn);
        btnPanel.add(deleteBtn);
        btnPanel.add(clearBtn);
        southPanel.add(btnPanel, BorderLayout.SOUTH);

        add(southPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> ajouter());
        updateBtn.addActionListener(e -> modifier());
        deleteBtn.addActionListener(e -> supprimer());
        clearBtn.addActionListener(e -> viderFormulaire());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaireDepuisSelection();
            }
        });

        chargerSalles();
    }

    @SuppressWarnings("unchecked")
    public void chargerSalles() {
        SwingWorkerHelper.executer(
                this,
                client::consulterSalles,
                resp -> {
                    if (resp.isSuccess() && resp.getData() instanceof List) {
                        salles = (List<Salle>) resp.getData();
                        tableModel.setRowCount(0);
                        for (Salle s : salles) {
                            tableModel.addRow(new Object[]{
                                    s.getId(),
                                    s.getNom(),
                                    s.getType(),
                                    s.getCapacite(),
                                    s.isDisponible() ? "Oui" : "Non"
                            });
                        }
                    }
                },
                null
        );
    }

    private void remplirFormulaireDepuisSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        for (Salle s : salles) {
            if (s.getId() == id) {
                selectedSalleId = s.getId();
                nomField.setText(s.getNom());
                typeField.setText(s.getType());
                capaciteField.setText(String.valueOf(s.getCapacite()));
                disponibleCheck.setSelected(s.isDisponible());
                break;
            }
        }
    }

    private Salle lireFormulaire(boolean avecId) {
        String nom = nomField.getText().trim();
        String type = typeField.getText().trim();
        if (nom.isEmpty() || type.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nom et type requis.", "Validation", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        try {
            int capacite = Integer.parseInt(capaciteField.getText().trim());
            if (capacite <= 0) {
                JOptionPane.showMessageDialog(this, "La capacité doit être positive.", "Validation", JOptionPane.WARNING_MESSAGE);
                return null;
            }
            boolean disponible = disponibleCheck.isSelected();
            if (avecId) {
                return new Salle(selectedSalleId, nom, type, capacite, disponible);
            }
            return new Salle(nom, type, capacite, disponible);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Capacité invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void ajouter() {
        Salle s = lireFormulaire(false);
        if (s == null) {
            return;
        }
        SwingWorkerHelper.executer(
                this,
                () -> client.ajouterSalle(s),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage());
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerSalles();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void modifier() {
        if (selectedSalleId <= 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une salle dans le tableau.", "Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Salle s = lireFormulaire(true);
        if (s == null) {
            return;
        }
        SwingWorkerHelper.executer(
                this,
                () -> client.modifierSalle(s),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage());
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerSalles();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void supprimer() {
        if (selectedSalleId <= 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une salle à supprimer.", "Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Supprimer cette salle ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        int id = selectedSalleId;
        SwingWorkerHelper.executer(
                this,
                () -> client.supprimerSalle(id),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage());
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerSalles();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void viderFormulaire() {
        selectedSalleId = -1;
        table.clearSelection();
        nomField.setText("");
        typeField.setText("");
        capaciteField.setText("");
        disponibleCheck.setSelected(true);
    }
}
