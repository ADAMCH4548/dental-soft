package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.ui.modules.common.SearchPicker;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Vector;
import javax.swing.*;
import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.AppointmentController;
import ma.dentalPro.ui.modules.clinical.controller.WaitingRoomController;
import ma.dentalPro.ui.modules.clinical.controller.Privileges;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Day planning of the cabinet. */
public class AppointmentsView extends JPanel {
    private final AppointmentController controller;
    private final WaitingRoomController room;
    private final UserPrincipal user;
    private final JTextField day = new JTextField(LocalDate.now().format(Ui.DATE), 10);
    private final JComboBox<Choice> doctorFilter = new JComboBox<>();
    private final ListTable<AppointmentDto> table = new ListTable<>(
            new Column<>("Début", a -> a.start().format(Ui.TIME)),
            new Column<>("Fin", a -> a.end().format(Ui.TIME)),
            new Column<>("Patient", AppointmentDto::patientName),
            new Column<>("Médecin", AppointmentDto::doctorName),
            new Column<>("Motif", AppointmentDto::reason),
            new Column<>("État", a -> a.status() == AppointmentStatus.CANCELLED ? "Annulé"
                    : a.consultationId() != null ? "Consulté" : "Planifié"));

    public AppointmentsView(AppointmentController controller, WaitingRoomController room,
                            UserPrincipal user) {
        this.controller = controller;
        this.room = room;
        this.user = user;

        doctorFilter.addItem(new Choice(null, "Tous les médecins"));
        controller.doctors(user).forEach(doctorFilter::addItem);
        doctorFilter.addActionListener(e -> Ui.run(this, this::refresh));
        day.addActionListener(e -> Ui.run(this, this::refresh));

        var filters = Ui.row(
                Ui.button("Jour précédent", Theme.Symbol.PREVIOUS, false, () -> move(-1)),
                day,
                Ui.button("Jour suivant", Theme.Symbol.NEXT, false, () -> move(1)),
                Ui.button("Aujourd'hui", Theme.Symbol.CALENDAR, false, () -> show(LocalDate.now())),
                doctorFilter);

        filters.add(Ui.button("Vue semaine", Theme.Symbol.CALENDAR, false,
                () -> WeekDialog.show(this, controller, user, Ui.date(day.getText()))));
        var actions = Ui.row();
        if (Privileges.has(user, Privileges.APPOINTMENT_MANAGE)) {
            actions.add(Ui.button("Nouveau RDV", Theme.Symbol.ADD, true, () -> edit(null)));
            actions.add(Ui.button("Modifier", Theme.Symbol.EDIT, false, () -> edit(table.require())));
            actions.add(Ui.button("Annuler le RDV", Theme.Symbol.DELETE, false, this::cancel));
            actions.add(Ui.button("En salle d’attente", Theme.Symbol.PATIENT, false, () -> {
                room.arrive(table.require().id(), user);
                Alert.success(this, "Arrivée enregistrée en salle d’attente.");
            }));
        }
        Ui.layout(this, "Rendez-vous", Theme.Symbol.APPOINTMENT, filters, table, actions);
        refresh();
    }

    private void refresh() {
        var doctor = (Choice) doctorFilter.getSelectedItem();
        table.setRows(controller.findByDay(Ui.date(day.getText()), doctor == null ? null : doctor.id(), user));
    }

    private void show(LocalDate date) {
        day.setText(date.format(Ui.DATE));
        refresh();
    }

    private void move(int days) { show(Ui.date(day.getText()).plusDays(days)); }

    private void edit(AppointmentDto current) {
        var patient = new SearchPicker(controller.patients(user));
        var doctor = new JComboBox<>(new Vector<>(controller.doctors(user)));
        var next = LocalDateTime.now().plusHours(1).withMinute(0);
        var start = current == null ? next : current.start();
        var date = new JTextField(current == null && Ui.date(day.getText()).isAfter(LocalDate.now())
                ? day.getText() : start.toLocalDate().format(Ui.DATE));
        var time = new JTextField(start.format(Ui.TIME));
        var duration = new JSpinner(new SpinnerNumberModel(current == null ? 30
                : (int) java.time.Duration.between(current.start(), current.end()).toMinutes(), 5, 480, 5));
        var reason = new JTextField(current == null ? "" : current.reason(), 24);
        var notes = new JTextField(current == null ? "" : current.notes(), 24);
        if (current != null) {
            patient.select(current.patientId());
            select(doctor, current.doctorId());
        } else {
            select(doctor, user.id());
        }
        Ui.form(this, current == null ? "Nouveau RDV" : "Modifier le rendez-vous", () -> {
            var p = patient.selected();
            var d = (Choice) doctor.getSelectedItem();
            var begin = Ui.date(date.getText()).atTime(Ui.time(time.getText()));
            controller.save(current == null ? null : current.id(), new AppointmentRequest(
                    p == null ? null : p.id(), d == null ? null : d.id(), begin,
                    begin.plusMinutes((Integer) duration.getValue()), reason.getText(), notes.getText()), user);
            show(begin.toLocalDate());
        }, "Patient", patient, "Médecin", doctor, "Date (jj/mm/aaaa)", date, "Heure (hh:mm)", time,
                "Durée (minutes)", duration, "Motif", reason, "Notes", notes);
    }

    private static void select(JComboBox<Choice> combo, Long id) {
        for (var i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id().equals(id)) combo.setSelectedIndex(i);
        }
    }

    private void cancel() {
        var appointment = table.require();
        if (Alert.confirm(this, "Annuler le rendez-vous de " + appointment.patientName() + " ?")) {
            controller.cancel(appointment.id(), user);
            refresh();
        }
    }
}
