package ma.dentalPro.ui.modules.clinical.view;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.Vector;
import javax.swing.*;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.appointment.response.WaitingEntry;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.ui.modules.clinical.controller.*;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.SearchPicker;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class WaitingRoomView extends JPanel {
    private final WaitingRoomController room;
    private final AppointmentController appointments;
    private final UserPrincipal user;
    private final JLabel summary = new JLabel();
    private List<WaitingEntry> rows = List.of();
    private final ListTable<WaitingEntry> table = new ListTable<>(
            new Column<>("Arrivée", e -> e.arrivedAt().toLocalDate().equals(LocalDate.now())
                    ? e.arrivedAt().format(Ui.TIME) : Theme.formatDateTime(e.arrivedAt())),
            new Column<>("Patient", WaitingEntry::patientName),
            new Column<>("Médecin", WaitingEntry::doctorName),
            new Column<>("Visite", e -> e.appointmentId() == null ? "Sans RDV" : "Rendez-vous"),
            new Column<>("Motif", WaitingEntry::reason),
            new Column<>("État", e -> e.calledAt() == null ? "En attente" :
                    (e.acknowledged() ? "Appel reçu • " : "Appelé • ") + e.calledAt().format(Ui.TIME)));

    public WaitingRoomView(WaitingRoomController room, AppointmentController appointments,
                           ConsultationController consultations, UserPrincipal user, boolean dashboard,
                           Runnable afterConsultation) {
        this.room = room;
        this.appointments = appointments;
        this.user = user;
        var top = Ui.row(summary, Ui.button("Actualiser", Theme.Symbol.REFRESH, false, this::refresh));
        var actions = Ui.row();
        if (Privileges.has(user, Privileges.APPOINTMENT_MANAGE)) {
            top.add(Ui.button("Arrivée sur RDV", Theme.Symbol.APPOINTMENT, false, this::arrive));
            top.add(Ui.button("Sans rendez-vous", Theme.Symbol.ADD, false, this::walkIn));
        }
        if (user.role() == RoleType.MEDECIN && Privileges.has(user, Privileges.CONSULTATION_MANAGE)) {
            actions.add(Ui.button("Appeler le patient", Theme.Symbol.PATIENT, false, () -> {
                room.call(table.require().id(), user);
                refresh();
            }));
            actions.add(Ui.button("Démarrer la consultation", Theme.Symbol.CONSULTATION, true, () -> {
                var consultation = room.start(table.require().id(), user);
                ConsultationDialog.show(this, consultations, user, consultation);
                refresh();
                afterConsultation.run();
            }));
        }
        if (Privileges.has(user, Privileges.APPOINTMENT_MANAGE)) {
            actions.add(Ui.button("Retirer de la file", Theme.Symbol.DELETE, false, () -> {
                var e = table.require();
                if (Alert.confirm(this, "Retirer " + e.patientName() + " de la salle d’attente ?")) {
                    room.remove(e.id(), user);
                    refresh();
                }
            }));
        }
        if (dashboard) {
            setLayout(new BorderLayout());
            add(top, BorderLayout.NORTH);
            add(table, BorderLayout.CENTER);
            add(actions, BorderLayout.SOUTH);
        } else Ui.layout(this, "Salle d’attente", Theme.Symbol.PATIENT, top, table, actions);
        var timer = new Timer(5000, e -> poll());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) { poll(); timer.start(); }
                else timer.stop();
            }
        });
        poll();
    }

    private void poll() {
        try { refresh(); }
        catch (RuntimeException error) { summary.setText("File indisponible • vérifiez la base"); }
    }

    private void refresh() {
        var next = room.queue(user);
        long called = next.stream().filter(e -> e.calledAt() != null).count();
        summary.setText("En attente : " + (next.size() - called) + "   •   Appelés : " + called);
        if (rows.equals(next)) return;
        var selected = table.selected();
        rows = next;
        table.setRows(rows);
        if (selected != null) {
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).id() == selected.id()) {
                    int index = table.getTable().convertRowIndexToView(i);
                    if (index >= 0) table.getTable().setRowSelectionInterval(index, index);
                }
            }
        }
    }

    private void arrive() {
        var doctor = user.role() == RoleType.MEDECIN ? user.id() : null;
        var choices = appointments.findByDay(LocalDate.now(), doctor, user).stream()
                .filter(a -> a.status() == AppointmentStatus.PLANNED && a.consultationId() == null)
                .filter(a -> rows.stream().noneMatch(e -> e.patientId() == a.patientId()))
                .map(a -> new Choice(a.id(), a.start().format(Ui.TIME) + " • " + a.patientName()
                        + " • " + a.doctorName())).toList();
        if (choices.isEmpty()) { Alert.info(this, "Aucun rendez-vous disponible aujourd’hui."); return; }
        var picker = new JComboBox<>(new Vector<>(choices));
        Ui.form(this, "Confirmer l’arrivée", () -> room.arrive(((Choice) picker.getSelectedItem()).id(), user),
                "Rendez-vous du jour", picker);
        refresh();
    }

    private void walkIn() {
        var picker = new SearchPicker(appointments.patients(user));
        var doctors = new JComboBox<>(new Vector<>(appointments.doctors(user)));
        if (user.role() == RoleType.MEDECIN) {
            for (int i = 0; i < doctors.getItemCount(); i++)
                if (doctors.getItemAt(i).id().equals(user.id())) doctors.setSelectedIndex(i);
            doctors.setEnabled(false);
        }
        var reason = new JTextField(24);
        Ui.form(this, "Arrivée sans rendez-vous", () -> {
            var patient = picker.selected();
            var doctor = (Choice) doctors.getSelectedItem();
            if (patient == null || doctor == null) throw new BusinessRuleException("Choisissez un patient et un médecin.");
            room.walkIn(patient.id(), doctor.id(), reason.getText(), user);
        }, "Patient", picker, "Médecin", doctors, "Motif", reason);
        refresh();
    }
}
