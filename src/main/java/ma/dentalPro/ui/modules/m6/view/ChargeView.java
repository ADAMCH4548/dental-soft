package ma.dentalPro.ui.modules.m6.view;
import ma.dentalPro.ui.modules.m6.controller.impl.ChargeController;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import javax.swing.*;

public final class ChargeView extends JPanel {
    public ChargeView(ChargeController controller) {
        super(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));
        var form = new JPanel(new GridLayout(0, 2, 8, 8));
        var titre = new JTextField(); var date = new JTextField(LocalDate.now().toString());
        var montant = new JTextField(); var description = new JTextField();
        form.add(new JLabel("Titre *")); form.add(titre);
        form.add(new JLabel("Date * (AAAA-MM-JJ)")); form.add(date);
        form.add(new JLabel("Montant MAD *")); form.add(montant);
        form.add(new JLabel("Description")); form.add(description);
        var submit = new JButton("Enregistrer la charge");
        var status = new JLabel(" ");
        submit.addActionListener(event -> {
            String t = titre.getText(), d = date.getText(), m = montant.getText(), desc = description.getText();
            submit.setEnabled(false); status.setText("Enregistrement en cours…");
            new SwingWorker<Void, Void>() {
                protected Void doInBackground() { controller.enregistrer(t, d, m, desc); return null; }
                protected void done() {
                    submit.setEnabled(true);
                    try { get(); status.setText("Charge enregistrée."); titre.setText(""); montant.setText(""); description.setText(""); }
                    catch (Exception ex) { var cause = ex.getCause() == null ? ex : ex.getCause(); status.setText("Erreur : " + (cause instanceof java.time.format.DateTimeParseException ? "Date invalide." : cause instanceof NumberFormatException ? "Montant invalide." : cause.getMessage())); }
                }
            }.execute();
        });
        var bottom = new JPanel(new BorderLayout()); bottom.add(submit, BorderLayout.WEST); bottom.add(status, BorderLayout.SOUTH);
        add(new JLabel("Charges du cabinet"), BorderLayout.NORTH); add(form, BorderLayout.CENTER); add(bottom, BorderLayout.SOUTH);
    }
}
