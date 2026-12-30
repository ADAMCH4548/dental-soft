package ma.dentalPro.ui.modules.clinical.view;

import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.AppointmentController;
import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import ma.dentalPro.ui.modules.clinical.controller.Privileges;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController;
import ma.dentalPro.ui.view.palette.Theme;

/** Everything that happened for one patient. Tabs follow the user's privileges. */
public class PatientHistoryView extends JPanel {

    public PatientHistoryView(long patientId, String patientName, UserPrincipal user) {
        var context = ApplicationContext.getInstance();
        var tabs = new JTabbedPane();
        var actions = Ui.row();

        if (Privileges.has(user, Privileges.APPOINTMENT_READ)) {
            var table = new ListTable<AppointmentDto>(
                    new Column<>("Date", a -> Theme.formatDateTime(a.start())),
                    new Column<>("Médecin", AppointmentDto::doctorName),
                    new Column<>("Motif", AppointmentDto::reason),
                    new Column<>("État", a -> a.status() == AppointmentStatus.CANCELLED ? "Annulé"
                            : a.consultationId() != null ? "Consulté" : "Planifié"));
            table.setRows(context.getBean(AppointmentController.class).findByPatient(patientId, user));
            tabs.addTab("Rendez-vous", table);
        }
        if (Privileges.has(user, Privileges.CONSULTATION_READ)) {
            var controller = context.getBean(ConsultationController.class);
            var notes = Privileges.has(user, Privileges.CONSULTATION_MANAGE);
            var table = new ListTable<ConsultationDto>(
                    new Column<>("Date", c -> Theme.formatDateTime(c.date())),
                    new Column<>("Médecin", ConsultationDto::doctorName),
                    new Column<>(notes ? "Diagnostic" : "Motif", c -> notes ? c.diagnosis() : c.reason()),
                    new Column<>("Total", c -> Ui.money(c.total())));
            Runnable load = () -> table.setRows(controller.findByPatient(patientId, user));
            load.run();
            tabs.addTab("Consultations", table);
            actions.add(Ui.button("Ouvrir la consultation", Theme.Symbol.DETAILS, false, () -> {
                ConsultationDialog.show(this, controller, user, controller.findById(table.require().id(), user));
                load.run();
            }));
        }
        if (user.privileges().contains("INVOICE_READ")) {
            var table = new ListTable<InvoiceDto>(
                    new Column<>("Numéro", InvoiceDto::number),
                    new Column<>("Date", i -> Theme.formatDateTime(i.invoiceDate())),
                    new Column<>("Total", i -> Ui.money(i.totalAmount())),
                    new Column<>("État", i -> i.status() == InvoiceStatus.DRAFT ? "Brouillon" : "Validée"));
            table.setRows(context.getBean(InvoiceController.class).findByPatientId(patientId, user));
            tabs.addTab("Factures", table);
        }
        Ui.layout(this, "Historique de " + patientName, Theme.Symbol.CLOCK, Ui.row(), tabs, actions);
    }
}
