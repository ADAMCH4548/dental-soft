package ma.dentalPro.ui.modules.clinical.view;

import javax.swing.*;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.WaitingRoomController;
import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import ma.dentalPro.ui.modules.clinical.controller.Privileges;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class ConsultationsView extends JPanel {
    private final ConsultationController controller;
    private final WaitingRoomController room;
    private final InvoiceController invoices;
    private final UserPrincipal user;
    private final long patientId;
    private final ListTable<ConsultationDto> table = new ListTable<>(
            new Column<>("Date", c -> Theme.formatDateTime(c.date())),
            new Column<>("Médecin", ConsultationDto::doctorName),
            new Column<>("Motif", ConsultationDto::reason),
            new Column<>("Total", c -> Ui.money(c.total())),
            new Column<>("État", c -> c.isOpen() ? "En cours" : c.invoiceId() == null ? "Validée" : "Facturée"));

    public ConsultationsView(ConsultationController controller, WaitingRoomController room,
                             InvoiceController invoices, UserPrincipal user, long patientId) {
        this.controller = controller;
        this.room = room;
        this.invoices = invoices;
        this.user = user;
        this.patientId = patientId;
        setLayout(new java.awt.BorderLayout());
        add(table, java.awt.BorderLayout.CENTER);
        var actions = new JPanel(new java.awt.GridLayout(1, 0, Theme.SPACE_XS, 0));
        actions.add(Ui.button("Ouvrir", Theme.Symbol.DETAILS, false, this::open));
        if (Privileges.has(user, Privileges.CONSULTATION_MANAGE)) {
            actions.add(Ui.button("Démarrer", Theme.Symbol.ADD, true, this::start));
        }
        if (Privileges.has(user, "INVOICE_CREATE")) {
            actions.add(Ui.button("Facturer", Theme.Symbol.FINANCE, false, this::invoice));
        }
        actions.add(Ui.button("Actualiser", Theme.Symbol.REFRESH, false, this::refresh));
        add(actions, java.awt.BorderLayout.SOUTH);
        refresh();
    }

    private void refresh() {
        table.setRows(controller.findByPatient(patientId, user));
    }

    private void open() {
        ConsultationDialog.show(this, controller, user, controller.findById(table.require().id(), user));
        refresh();
    }

    private void start() {
        var waiting = room.queue(user).stream().filter(e -> e.patientId() == patientId).findFirst();
        var created = new ConsultationDto[1];
        if (waiting.isPresent()) {
            created[0] = room.start(waiting.get().id(), user);
        } else {
            var reason = new JTextField(24);
            Ui.form(this, "Consultation sans rendez-vous", () ->
                    created[0] = room.startFromRecord(patientId, reason.getText(), user), "Motif", reason);
        }
        if (created[0] != null) ConsultationDialog.show(this, controller, user, created[0]);
        refresh();
    }

    private void invoice() {
        var created = invoices.createFromConsultation(table.require().id(), user);
        Alert.success(this, "Facture " + created.number() + " créée (brouillon).");
        refresh();
    }
}
