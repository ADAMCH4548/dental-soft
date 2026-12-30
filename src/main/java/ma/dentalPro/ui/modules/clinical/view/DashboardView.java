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

/** Today's activity, shown after login. A doctor sees their own appointments and consultations. */
public class DashboardView extends JPanel {
    public DashboardView(AppointmentController appointments, ConsultationController consultations,
                         InvoiceController invoices, UserPrincipal user) {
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
        open.setRows(consultations.findAll(user).stream()
                .filter(c -> c.isOpen() && (doctorId == null || c.doctorId().equals(doctorId))).toList());

        var drafts = new ListTable<InvoiceDto>(
                new Column<>("Numéro", InvoiceDto::number),
                new Column<>("Date", i -> Theme.formatDateTime(i.invoiceDate())),
                new Column<>("Total", i -> Ui.money(i.totalAmount())));
        drafts.setRows(invoices.findAll(user).stream().filter(i -> i.status() == InvoiceStatus.DRAFT).toList());

        var tabs = new JTabbedPane();
        tabs.addTab("Rendez-vous du jour (" + today.getRowTotal() + ")", today);
        tabs.addTab("Consultations en cours (" + open.getRowTotal() + ")", open);
        tabs.addTab("Factures brouillon (" + drafts.getRowTotal() + ")", drafts);
        Ui.layout(this, "Tableau de bord", Theme.Symbol.CALENDAR, Ui.row(), tabs, Ui.row());
    }
}
