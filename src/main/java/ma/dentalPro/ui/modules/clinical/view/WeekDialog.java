package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.AppointmentController;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Vector;

/** Weekly planning of one doctor. */
public final class WeekDialog {
    private WeekDialog() {}

    public static void show(Component parent, AppointmentController controller, UserPrincipal user, LocalDate day) {
        var dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Semaine",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(panel(controller, user, day));
        dialog.setSize(1000, 640);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    static JPanel panel(AppointmentController controller, UserPrincipal user, LocalDate day) {
        var doctor = new JComboBox<>(new Vector<>(controller.doctors(user)));
        for (var i = 0; i < doctor.getItemCount(); i++) {
            if (doctor.getItemAt(i).id().equals(user.id())) doctor.setSelectedIndex(i);
        }
        var model = new DefaultTableModel() {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        var table = new JTable(model);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
        var title = new JLabel();
        var monday = new LocalDate[]{day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))};
        var header = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.FRENCH);
        Runnable refresh = () -> {
            var choice = (Choice) doctor.getSelectedItem();
            title.setText("Semaine du " + monday[0].format(Ui.DATE));
            var columns = new Vector<String>();
            columns.add("Heure");
            for (var d = 0; d < 7; d++) columns.add(monday[0].plusDays(d).format(header));
            var rows = new Vector<Vector<Object>>();
            if (choice != null) {
                var grid = new WeekGrid(monday[0], controller.findByWeek(monday[0], choice.id(), user));
                for (var r = 0; r < grid.rows(); r++) {
                    var row = new Vector<Object>();
                    row.add(grid.time(r).format(Ui.TIME));
                    for (var d = 0; d < 7; d++) row.add(grid.cell(r, d));
                    rows.add(row);
                }
            }
            model.setDataVector(rows, columns);
        };
        doctor.addActionListener(e -> Ui.run(table, refresh));
        var bar = Ui.row(
                Ui.button("Semaine précédente", Theme.Symbol.PREVIOUS, false, () -> {
                    monday[0] = monday[0].minusWeeks(1);
                    refresh.run();
                }),
                title,
                Ui.button("Semaine suivante", Theme.Symbol.NEXT, false, () -> {
                    monday[0] = monday[0].plusWeeks(1);
                    refresh.run();
                }),
                doctor);
        refresh.run();
        var panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(bar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }
}
