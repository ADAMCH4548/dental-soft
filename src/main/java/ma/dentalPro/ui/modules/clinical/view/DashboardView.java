package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.AppointmentController;
import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController;
import ma.dentalPro.ui.view.palette.Theme;

import javax.swing.*;
import java.time.LocalDate;
import ma.dentalPro.ui.modules.clinical.controller.WaitingRoomController;

/** Today's activity, shown after login. A doctor sees their own appointments and consultations. */
public class DashboardView extends JPanel {
    public DashboardView(AppointmentController appointments, ConsultationController consultations,
                         InvoiceController invoices, WaitingRoomController room, UserPrincipal user) {
        var tabs = new JTabbedPane();
        var doctorId = user.role() == RoleType.MEDECIN ? user.id() : null;

        var today = new ListTable<AppointmentDto>(
                new Column<>("Heure", a -> a.start().format(Ui.TIME)),
                new Column<>("Patient", AppointmentDto::patientName),
                new Column<>("Médecin", AppointmentDto::doctorName),
                new Column<>("Motif", AppointmentDto::reason));
        today.setRows(appointments.findByDay(LocalDate.now(), doctorId, user).stream()
                .filter(a -> a.status() != AppointmentStatus.CANCELLED).toList());

        var open = new ListTable<ConsultationDto>(
                new Column<>("Date", c -> Theme.formatDateTime(c.date())),
                new Column<>("Patient", ConsultationDto::patientName),
                new Column<>("Médecin", ConsultationDto::doctorName),
                new Column<>("Motif", ConsultationDto::reason));

        var drafts = new ListTable<InvoiceDto>(
                new Column<>("Numéro", InvoiceDto::number),
                new Column<>("Date", i -> Theme.formatDateTime(i.invoiceDate())),
                new Column<>("Total", i -> Ui.money(i.totalAmount())));
        drafts.setRows(invoices.findAll(user).stream().filter(i -> i.status() == InvoiceStatus.DRAFT).toList());

        Runnable reload = () -> {
            open.setRows(consultations.findAll(user).stream()
                    .filter(c -> c.isOpen() && (doctorId == null || c.doctorId().equals(doctorId))).toList());
            tabs.setTitleAt(tabs.indexOfComponent(open), "Consultations en cours (" + open.getRowTotal() + ")");
        };
        tabs.addTab("File d’attente", new WaitingRoomView(room, appointments, consultations, user, true, reload));
        tabs.addTab("Rendez-vous du jour (" + today.getRowTotal() + ")", today);
        tabs.addTab("Consultations en cours", open);
        tabs.addTab("Factures brouillon (" + drafts.getRowTotal() + ")", drafts);
        reload.run();
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedComponent() == open) Ui.run(this, reload);
        });
        Ui.layout(this, doctorId == null ? "Tableau de bord • Secrétariat" : "Tableau de bord • Médecin",
                Theme.Symbol.CALENDAR, Ui.row(), tabs, Ui.row());
    }
}
