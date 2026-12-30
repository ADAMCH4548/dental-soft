package ma.dentalPro.ui.modules.clinical.view;

import java.awt.BorderLayout;
import java.awt.event.HierarchyEvent;
import javax.swing.*;
import ma.dentalPro.dto.appointment.response.WaitingEntry;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.WaitingRoomController;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;

/** Session-wide inbox. Acknowledgement is shared by the reception desk. */
public class PatientCallBanner extends JPanel {
    private final JLabel message = new JLabel();
    private final JButton confirm;
    private final WaitingRoomController room;
    private final UserPrincipal user;
    private WaitingEntry current;

    public PatientCallBanner(WaitingRoomController room, UserPrincipal user) {
        super(new BorderLayout());
        this.room = room;
        this.user = user;
        confirm = Ui.button("Appel reçu", Theme.Symbol.PATIENT, true, () -> {
            room.acknowledge(current.id(), user);
            refresh();
        });
        message.setFont(Theme.font(java.awt.Font.BOLD, 15));
        message.setForeground(Theme.PRIMARY);
        setBackground(Theme.SURFACE);
        setVisible(false);
        add(message, BorderLayout.CENTER);
        add(confirm, BorderLayout.EAST);
        var timer = new Timer(3000, e -> refresh());
        timer.setInitialDelay(0);
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) != 0) {
                if (isDisplayable()) timer.start();
                else timer.stop();
            }
        });
    }

    private void refresh() {
        try {
            var calls = room.calls(user);
            current = calls.isEmpty() ? null : calls.getFirst();
            setVisible(current != null);
            if (current == null) return;
            confirm.setVisible(true);
            message.setText("    " + current.calledAt().format(Ui.TIME) + "    " + current.doctorName()
                    + (current.active() ? " appelle " : " a appelé ") + current.patientName()
                    + (current.active() ? "" : " • Consultation démarrée")
                    + (calls.size() > 1 ? "    •    " + calls.size() + " appels à confirmer" : ""));
        } catch (RuntimeException error) {
            confirm.setVisible(false);
            message.setText("    Appels indisponibles • vérifiez la connexion et la mise à jour de la base.");
            setVisible(true);
        }
    }
}
