package ma.dentalPro.ui.modules.invoice.view;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.dto.invoice.response.InvoiceDto;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class InvoicesView extends JPanel {
    private final InvoiceController controller;
    private final UserPrincipal user;
    private final JTextField from = new JTextField(10);
    private final JTextField to = new JTextField(10);
    private final ListTable<InvoiceDto> table = new ListTable<>(
            new Column<>("Numéro", InvoiceDto::number),
            new Column<>("Date", i -> Theme.formatDateTime(i.invoiceDate())),
            new Column<>("Total", i -> Ui.money(i.totalAmount())),
            new Column<>("État", i -> i.status() == InvoiceStatus.DRAFT ? "Brouillon" : "Validée"));

    public InvoicesView(InvoiceController controller, UserPrincipal user) {
        this.controller = controller;
        this.user = user;
        var filters = Ui.row(new JLabel("Du"), from, new JLabel("au"), to,
                Ui.button("Filtrer", Theme.Symbol.SEARCH, false, this::refresh),
                Ui.button("Tout afficher", Theme.Symbol.REFRESH, false, () -> {
                    from.setText("");
                    to.setText("");
                    refresh();
                }));
        var actions = Ui.row(Ui.button("Détails", Theme.Symbol.DETAILS, false, this::details));
        if (user.privileges().contains("INVOICE_VALIDATE")) {
            actions.add(Ui.button("Valider", Theme.Symbol.INSURANCE, false, this::validateInvoice));
        }
        actions.add(Ui.button("Exporter en PDF", Theme.Symbol.SAVE, true, this::export));
        Ui.layout(this, "Factures", Theme.Symbol.FINANCE, filters, table, actions);
        refresh();
    }

    /** Both filter fields empty: all invoices. One empty: open-ended range. */
    private void refresh() {
        if (from.getText().isBlank() && to.getText().isBlank()) {
            table.setRows(controller.findAll(user));
            return;
        }
        var start = from.getText().isBlank() ? LocalDate.of(2000, 1, 1) : Ui.date(from.getText());
        var end = to.getText().isBlank() ? LocalDate.now() : Ui.date(to.getText());
        if (end.isBefore(start)) {
            throw new ma.dentalPro.service.shared.exception.BusinessRuleException(
                    "La date de fin précède la date de début.");
        }
        table.setRows(controller.findByDateRange(start, end, user));
    }

    private void details() {
        var invoice = table.require();
        var lines = new ListTable<InvoiceLineDto>(
                new Column<>("Acte", InvoiceLineDto::label),
                new Column<>("Qté", InvoiceLineDto::quantity),
                new Column<>("Prix unitaire", l -> Ui.money(l.unitPrice())),
                new Column<>("Montant", l -> Ui.money(l.lineAmount())));
        lines.setRows(controller.getLines(invoice.id(), user));
        lines.setPreferredSize(new Dimension(720, 300));
        JOptionPane.showMessageDialog(this, lines,
                invoice.number() + " — " + Ui.money(invoice.totalAmount()), JOptionPane.PLAIN_MESSAGE);
    }

    private void validateInvoice() {
        var invoice = table.require();
        if (Alert.confirm(this, "Valider la facture " + invoice.number() + " ? Elle ne sera plus modifiable.")) {
            controller.validate(invoice.id(), user);
            refresh();
        }
    }

    private void export() {
        var invoice = table.require();
        var path = Ui.choosePdf(this, invoice.number());
        if (path == null) return;
        controller.exportPdf(invoice.id(), path, user);
        Alert.success(this, "Facture enregistrée :\n" + path.toAbsolutePath());
    }
}
