package ma.dentalPro.ui.modules.m6.view;
import ma.dentalPro.ui.modules.m6.controller.impl.DashboardController;
import ma.dentalPro.service.m6.impl.DashboardService;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Dimension;
import ma.dentalPro.ui.view.palette.fields.CustomDateField;
import java.time.LocalDate;
import javax.swing.*;

public final class DashboardView extends JPanel {
    public DashboardView(DashboardController controller) {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        var from = new CustomDateField();
        var to = new CustomDateField();
        from.setPreferredSize(new Dimension(240, 48));
        to.setPreferredSize(new Dimension(240, 48));
        from.setDate(LocalDate.now().withDayOfMonth(1));
        to.setDate(LocalDate.now());
        var refresh = new JButton("Actualiser");
        var header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.add(new JLabel("Du")); header.add(from); header.add(new JLabel("au")); header.add(to); header.add(refresh);
        var result = new JTextArea(); result.setEditable(false); result.setLineWrap(true); result.setWrapStyleWord(true);
        var status = new JLabel(" ");
        Runnable load = () -> {
            LocalDate start, end;
            try {
                start = from.getDate(); end = to.getDate();
                if (start == null || end == null) throw new IllegalArgumentException("Sélectionnez les deux dates.");
                if (start.isAfter(end)) throw new IllegalArgumentException("La date de début doit précéder la date de fin.");
            } catch (IllegalArgumentException ex) { status.setText(ex.getMessage()); return; }
            String a=start.toString(), b=end.toString(); refresh.setEnabled(false); status.setText("Chargement…");
            new SwingWorker<DashboardService.Result, Void>() {
                protected DashboardService.Result doInBackground() { return controller.consulter(a,b); }
                protected void done() {
                    refresh.setEnabled(true);
                    try {
                        var data=get();
                        result.setText("TABLEAU DE BORD\nPériode : " + data.debut() + " au " + data.fin()
                            + "\n\nCharges : " + (data.charges() == null ? "réservées au médecin" : data.charges().toPlainString() + " MAD")
                            + "\nRecettes : indisponibles (module paiements absent)"
                            + "\nSolde : indisponible (module paiements absent)"
                            + "\n\nRendez-vous du jour : indisponibles (module agenda absent)"
                            + "\nFile d’attente : indisponible (module agenda absent)"
                            + "\nPatients reçus et consultations : indisponibles (modules absents)"
                            + "\n\nFactures et reçus : impression indisponible (module facturation absent).");
                        status.setText("Données actualisées.");
                    } catch (Exception ex) { var cause=ex.getCause()==null?ex:ex.getCause(); status.setText("Impossible de charger : " + (cause instanceof java.time.format.DateTimeParseException ? "date invalide" : cause.getMessage())); }
                }
            }.execute();
        };
        refresh.addActionListener(e -> load.run()); add(header, BorderLayout.NORTH); add(new JScrollPane(result), BorderLayout.CENTER); add(status, BorderLayout.SOUTH); load.run();
    }
}
