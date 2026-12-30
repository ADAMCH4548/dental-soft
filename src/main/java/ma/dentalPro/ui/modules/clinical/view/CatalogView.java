package ma.dentalPro.ui.modules.clinical.view;

import javax.swing.*;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.CatalogController;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;

/** Dental procedures and their reference prices. */
public class CatalogView extends JPanel {
    private final CatalogController controller;
    private final UserPrincipal user;
    private final ListTable<ProcedureDto> table = new ListTable<>(
            new Column<>("Acte", ProcedureDto::label),
            new Column<>("Description", ProcedureDto::description),
            new Column<>("Tarif", p -> Ui.money(p.price())),
            new Column<>("Actif", p -> p.active() ? "Oui" : "Non"));

    public CatalogView(CatalogController controller, UserPrincipal user) {
        this.controller = controller;
        this.user = user;
        var actions = Ui.row(
                Ui.button("Nouvel acte", Theme.Symbol.ADD, true, () -> edit(null)),
                Ui.button("Modifier", Theme.Symbol.EDIT, false, () -> edit(table.require())));
        Ui.layout(this, "Catalogue des actes", Theme.Symbol.PRESCRIPTION, Ui.row(), table, actions);
        refresh();
    }

    private void refresh() { table.setRows(controller.procedures(user)); }

    private void edit(ProcedureDto item) {
        var label = new JTextField(item == null ? "" : item.label(), 24);
        var description = new JTextField(item == null ? "" : item.description(), 24);
        var price = new JTextField(item == null ? "" : item.price().toPlainString());
        var active = new JCheckBox("Proposé dans les consultations", item == null || item.active());
        Ui.form(this, item == null ? "Nouvel acte" : "Modifier l'acte", () -> {
            controller.saveProcedure(new ProcedureRequest(item == null ? null : item.id(), label.getText(),
                    description.getText(), Ui.amount(price.getText()), active.isSelected()), user);
            refresh();
        }, "Libellé", label, "Description", description, "Tarif (MAD)", price, "État", active);
    }
}
