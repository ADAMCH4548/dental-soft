package ma.dentalPro.ui.modules.m6.demo;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.text.MessageFormat;
import javax.swing.*;

/** Démonstration autonome : aucune connexion ni écriture dans la base du cabinet. */
public final class DemoM6 {
    private DemoM6() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            var frame = new JFrame("DentalSoft M6 — DÉMONSTRATION FICTIVE");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            var tabs = new JTabbedPane();
            var dashboard = new JTextArea(); dashboard.setEditable(false);
            var recettes = new BigDecimal("500.00"); var charges = new BigDecimal("200.00");
            dashboard.setText("DÉMONSTRATION — DONNÉES FICTIVES\nPériode fictive : 01/12/2026 au 31/12/2026\n\nRecettes encaissées : " + recettes + " MAD\nCharges : " + charges + " MAD\nSolde : " + recettes.subtract(charges) + " MAD\n\nRDV du jour : 2\nFile d’attente : 1\nPatients reçus : 1\nConsultations distinctes : 1");
            tabs.addTab("Tableau de bord fictif", new JScrollPane(dashboard));
            var document = new JTextArea(); document.setEditable(false);
            var type = new JComboBox<>(new String[]{"Facture fictive", "Reçu fictif"});
            Runnable update = () -> document.setText("DÉMONSTRATION — DOCUMENT FICTIF\n\n" + type.getSelectedItem() + " n° DEMO-001\nPatient : Patient Exemple\nAuteur : Utilisateur Démonstration\nDate : 08/12/2026\nMontant : 500.00 MAD\n\nCe document est un exemple et ne représente aucune opération réelle.");
            type.addActionListener(e -> update.run()); update.run();
            var print = new JButton("Imprimer / réimprimer");
            print.addActionListener(e -> { try { document.print(new MessageFormat("DÉMONSTRATION FICTIVE"), new MessageFormat("Page {0}")); } catch (Exception ex) { JOptionPane.showMessageDialog(frame, "Impression impossible : " + ex.getMessage()); } });
            var actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.add(type); actions.add(print);
            var preview = new JPanel(new BorderLayout()); preview.add(actions, BorderLayout.NORTH); preview.add(new JScrollPane(document), BorderLayout.CENTER);
            tabs.addTab("Prévisualisation fictive", preview);
            frame.add(tabs); frame.setSize(700, 500); frame.setLocationRelativeTo(null); frame.setVisible(true);
        });
    }
}
