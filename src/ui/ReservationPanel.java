package ui;

import model.Reservation;
import model.Salle;
import model.Utilisateur;
import network.ReservationClient;
import network.Response;
import utils.ReservationFileManager;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReservationPanel extends JPanel {

    private final ReservationClient client;
    private final Utilisateur utilisateur;
    private final Runnable onDataChanged;

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<Salle> salleCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField heureDebutField = new JTextField("09:00", 6);
    private final JTextField heureFinField = new JTextField("11:00", 6);
    private final JTextField motifField = new JTextField(20);
    private final JComboBox<String> statutCombo = new JComboBox<>(new String[]{"CONFIRMEE", "ANNULEE"});

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Reservation> toutesReservations = new ArrayList<>();
    private final Map<Integer, String> nomsSalles = new HashMap<>();
    private int selectedReservationId = -1;

    public ReservationPanel(ReservationClient client, Utilisateur utilisateur, Runnable onDataChanged) {
        this.client = client;
        this.utilisateur = utilisateur;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Rechercher :"));
        searchPanel.add(searchField);
        JButton searchBtn = new JButton("Filtrer");
        JButton resetSearchBtn = new JButton("Tout afficher");
        JButton refreshBtn = new JButton("Rafraîchir");
        searchPanel.add(searchBtn);
        searchPanel.add(resetSearchBtn);
        searchPanel.add(refreshBtn);
        add(searchPanel, BorderLayout.NORTH);

        String[] colonnes = {"ID", "ID Utilisateur", "Salle", "Date", "Début", "Fin", "Motif", "Statut"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        salleCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Salle) {
                    Salle s = (Salle) value;
                    setText(s.getNom() + " (" + s.getType() + " - " + s.getCapacite() + " pl.)");
                }
                return this;
            }
        });

        JPanel southPanel = new JPanel(new BorderLayout(5, 5));
        southPanel.setBorder(BorderFactory.createTitledBorder("Détails de la réservation"));

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; formPanel.add(new JLabel("Salle :"), gbc);
        gbc.gridx = 1; formPanel.add(salleCombo, gbc);
        gbc.gridx = 2; formPanel.add(new JLabel("Date (AAAA-MM-JJ) :"), gbc);
        gbc.gridx = 3; formPanel.add(dateField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; formPanel.add(new JLabel("Heure début (HH:MM) :"), gbc);
        gbc.gridx = 1; formPanel.add(heureDebutField, gbc);
        gbc.gridx = 2; formPanel.add(new JLabel("Heure fin (HH:MM) :"), gbc);
        gbc.gridx = 3; formPanel.add(heureFinField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; formPanel.add(new JLabel("Motif :"), gbc);
        gbc.gridx = 1; formPanel.add(motifField, gbc);
        gbc.gridx = 2; formPanel.add(new JLabel("Statut :"), gbc);
        gbc.gridx = 3; formPanel.add(statutCombo, gbc);

        southPanel.add(formPanel, BorderLayout.CENTER);

        JPanel crudBtnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        JButton addBtn = new JButton("Ajouter");
        JButton updateBtn = new JButton("Modifier");
        JButton cancelBtn = new JButton("Annuler réservation");
        JButton deleteBtn = new JButton("Supprimer");
        JButton clearBtn = new JButton("Vider");

        crudBtnPanel.add(addBtn);
        crudBtnPanel.add(updateBtn);
        crudBtnPanel.add(cancelBtn);
        crudBtnPanel.add(deleteBtn);
        crudBtnPanel.add(clearBtn);

        JPanel fileBtnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        JButton exportCsvBtn = new JButton("Exporter CSV");
        JButton saveBinBtn = new JButton("Sauvegarder Binaire");
        JButton loadBinBtn = new JButton("Charger Binaire");

        fileBtnPanel.add(exportCsvBtn);
        fileBtnPanel.add(saveBinBtn);
        fileBtnPanel.add(loadBinBtn);

        JPanel actionsPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        actionsPanel.add(crudBtnPanel);
        actionsPanel.add(fileBtnPanel);
        southPanel.add(actionsPanel, BorderLayout.SOUTH);

        add(southPanel, BorderLayout.SOUTH);

        searchBtn.addActionListener(e -> filtrerTable());
        resetSearchBtn.addActionListener(e -> {
            searchField.setText("");
            afficherReservations(toutesReservations);
        });
        refreshBtn.addActionListener(e -> chargerDonnees());
        addBtn.addActionListener(e -> ajouter());
        updateBtn.addActionListener(e -> modifier());
        cancelBtn.addActionListener(e -> annuler());
        deleteBtn.addActionListener(e -> supprimer());
        clearBtn.addActionListener(e -> viderFormulaire());
        exportCsvBtn.addActionListener(e -> exporterCSV());
        saveBinBtn.addActionListener(e -> sauvegarderBinaire());
        loadBinBtn.addActionListener(e -> chargerBinaire());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaireDepuisSelection();
            }
        });

        chargerDonnees();
    }

    @SuppressWarnings("unchecked")
    public void chargerDonnees() {
        SwingWorkerHelper.executer(
                this,
                () -> {
                    Response sallesResp = client.consulterSalles();
                    Response resResp = "ADMIN".equalsIgnoreCase(utilisateur.getRole())
                            ? client.consulterReservations()
                            : client.consulterReservationsUtilisateur(utilisateur.getId());
                    return new Response[]{sallesResp, resResp};
                },
                res -> {
                    if (res[0].isSuccess() && res[0].getData() instanceof List) {
                        List<Salle> salles = (List<Salle>) res[0].getData();
                        salleCombo.removeAllItems();
                        nomsSalles.clear();
                        for (Salle s : salles) {
                            nomsSalles.put(s.getId(), s.getNom());
                            salleCombo.addItem(s);
                        }
                    }
                    if (res[1].isSuccess() && res[1].getData() instanceof List) {
                        toutesReservations = (List<Reservation>) res[1].getData();
                        filtrerTable();
                    }
                },
                null
        );
    }

    private void filtrerTable() {
        String query = searchField.getText().trim().toLowerCase();
        if (query.isEmpty()) {
            afficherReservations(toutesReservations);
            return;
        }
        List<Reservation> filtrees = new ArrayList<>();
        for (Reservation r : toutesReservations) {
            String nomSalle = nomsSalles.getOrDefault(r.getIdSalle(), "Salle " + r.getIdSalle()).toLowerCase();
            String motif = r.getMotif() != null ? r.getMotif().toLowerCase() : "";
            String statut = r.getStatut() != null ? r.getStatut().toLowerCase() : "";
            String date = r.getDate() != null ? r.getDate().toString() : "";
            if (nomSalle.contains(query) || motif.contains(query) || statut.contains(query)
                    || date.contains(query) || String.valueOf(r.getId()).equals(query)) {
                filtrees.add(r);
            }
        }
        afficherReservations(filtrees);
    }

    private void afficherReservations(List<Reservation> list) {
        tableModel.setRowCount(0);
        for (Reservation r : list) {
            String nomSalle = nomsSalles.getOrDefault(r.getIdSalle(), "Salle #" + r.getIdSalle());
            tableModel.addRow(new Object[]{
                    r.getId(),
                    r.getIdUtilisateur(),
                    nomSalle,
                    r.getDate(),
                    r.getHeureDebut(),
                    r.getHeureFin(),
                    r.getMotif(),
                    r.getStatut()
            });
        }
    }

    private void remplirFormulaireDepuisSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        for (Reservation r : toutesReservations) {
            if (r.getId() == id) {
                selectedReservationId = r.getId();
                for (int i = 0; i < salleCombo.getItemCount(); i++) {
                    if (salleCombo.getItemAt(i).getId() == r.getIdSalle()) {
                        salleCombo.setSelectedIndex(i);
                        break;
                    }
                }
                dateField.setText(r.getDate().toString());
                heureDebutField.setText(r.getHeureDebut().toString());
                heureFinField.setText(r.getHeureFin().toString());
                motifField.setText(r.getMotif() != null ? r.getMotif() : "");
                statutCombo.setSelectedItem(r.getStatut());
                break;
            }
        }
    }

    private Reservation lireFormulaire(boolean avecId) {
        Salle salle = (Salle) salleCombo.getSelectedItem();
        if (salle == null) {
            JOptionPane.showMessageDialog(this, "Veuillez sélectionner une salle.", "Validation", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            LocalTime debut = LocalTime.parse(heureDebutField.getText().trim());
            LocalTime fin = LocalTime.parse(heureFinField.getText().trim());
            if (!debut.isBefore(fin)) {
                JOptionPane.showMessageDialog(this, "L'heure de début doit être antérieure à l'heure de fin.", "Validation", JOptionPane.WARNING_MESSAGE);
                return null;
            }
            String motif = motifField.getText().trim();
            String statut = (String) statutCombo.getSelectedItem();
            if (avecId) {
                return new Reservation(selectedReservationId, utilisateur.getId(), salle.getId(), date, debut, fin, motif, statut);
            }
            return new Reservation(utilisateur.getId(), salle.getId(), date, debut, fin, motif, statut);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format de date (AAAA-MM-JJ) ou d'heure (HH:MM) invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void ajouter() {
        Reservation r = lireFormulaire(false);
        if (r == null) {
            return;
        }
        SwingWorkerHelper.executer(
                this,
                () -> client.ajouterReservation(r),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage(), resp.isSuccess() ? "Succès" : "Indisponible",
                            resp.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerDonnees();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void modifier() {
        if (selectedReservationId <= 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une réservation dans le tableau.", "Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Reservation r = lireFormulaire(true);
        if (r == null) {
            return;
        }
        SwingWorkerHelper.executer(
                this,
                () -> client.modifierReservation(r),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage(), resp.isSuccess() ? "Succès" : "Erreur",
                            resp.isSuccess() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerDonnees();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void annuler() {
        if (selectedReservationId <= 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une réservation à annuler.", "Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = selectedReservationId;
        SwingWorkerHelper.executer(
                this,
                () -> client.annulerReservation(id),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage());
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerDonnees();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void supprimer() {
        if (selectedReservationId <= 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une réservation à supprimer.", "Information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Supprimer définitivement cette réservation ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        int id = selectedReservationId;
        SwingWorkerHelper.executer(
                this,
                () -> client.supprimerReservation(id),
                resp -> {
                    JOptionPane.showMessageDialog(this, resp.getMessage());
                    if (resp.isSuccess()) {
                        viderFormulaire();
                        chargerDonnees();
                        if (onDataChanged != null) {
                            onDataChanged.run();
                        }
                    }
                },
                null
        );
    }

    private void viderFormulaire() {
        selectedReservationId = -1;
        table.clearSelection();
        dateField.setText(LocalDate.now().toString());
        heureDebutField.setText("09:00");
        heureFinField.setText("11:00");
        motifField.setText("");
        statutCombo.setSelectedIndex(0);
    }

    private void exporterCSV() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("reservations.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = chooser.getSelectedFile();
        List<Reservation> snapshot = new ArrayList<>(toutesReservations);
        SwingWorkerHelper.executer(
                this,
                () -> {
                    ReservationFileManager.exporterCSV(snapshot, fichier);
                    return null;
                },
                res -> JOptionPane.showMessageDialog(this, "Export CSV réussi : " + fichier.getName()),
                null
        );
    }

    private void sauvegarderBinaire() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("reservations.dat"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = chooser.getSelectedFile();
        List<Reservation> snapshot = new ArrayList<>(toutesReservations);
        SwingWorkerHelper.executer(
                this,
                () -> {
                    ReservationFileManager.sauvegarderBinaire(snapshot, fichier);
                    return null;
                },
                res -> JOptionPane.showMessageDialog(this, "Sauvegarde binaire réussie : " + fichier.getName()),
                null
        );
    }

    private void chargerBinaire() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("reservations.dat"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = chooser.getSelectedFile();
        SwingWorkerHelper.executer(
                this,
                () -> ReservationFileManager.chargerBinaire(fichier),
                list -> {
                    toutesReservations = list;
                    afficherReservations(list);
                    JOptionPane.showMessageDialog(this, list.size() + " réservation(s) chargée(s) depuis " + fichier.getName());
                },
                null
        );
    }
}
