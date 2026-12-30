package ma.dentalPro.ui.modules.clinical.view;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.dto.document.request.PrescriptionItem;
import ma.dentalPro.service.clinical.impl.PrescriptionFormatter;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.ui.modules.common.Ui;

/** Enters the medication lines of a prescription one by one. */
final class PrescriptionEditor extends JPanel {

    private final JTextField medication = new JTextField(24);
    private final JTextField dosage = new JTextField(24);
    private final JTextField duration = new JTextField(24);
    private final JTextField instructions = new JTextField(24);
    private final DefaultListModel<PrescriptionItem> model = new DefaultListModel<>();
    private final JList<PrescriptionItem> list = new JList<>(model);

    PrescriptionEditor() {
        super(new BorderLayout(0, 8));
        var form = new JPanel(new GridBagLayout());
        var c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        row(form, c, 0, "Médicament *", medication);
        row(form, c, 1, "Posologie", dosage);
        row(form, c, 2, "Durée", duration);
        row(form, c, 3, "Remarque", instructions);
        // Enter adds the line instead of saving the whole prescription.
        for (var field : List.of(medication, dosage, duration, instructions)) {
            field.addActionListener(e -> Ui.run(this, this::addLine));
        }
        dosage.setToolTipText("Ex. : 1 comprimé 3 fois par jour");
        duration.setToolTipText("Ex. : pendant 7 jours");

        var add = new JButton("Ajouter à l'ordonnance");
        add.addActionListener(e -> Ui.run(this, this::addLine));
        var remove = new JButton("Retirer la ligne");
        remove.addActionListener(e -> Ui.run(this, this::removeSelected));
        var buttons = Ui.row(add, remove);

        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object value, int index,
                                                          boolean selected, boolean focus) {
                var text = (index + 1) + ". " + PrescriptionFormatter.summary((PrescriptionItem) value)
                        .replace("\n   ", " — ");
                return super.getListCellRendererComponent(l, text, index, selected, focus);
            }
        });
        var scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, 130));

        var top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private static void row(JPanel form, GridBagConstraints c, int y, String label, JTextField field) {
        c.gridy = y;
        c.gridx = 0;
        c.weightx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(field, c);
    }

    private boolean hasPendingText() {
        return !(medication.getText().isBlank() && dosage.getText().isBlank()
                && duration.getText().isBlank() && instructions.getText().isBlank());
    }

    private void addLine() {
        var item = new PrescriptionItem(medication.getText(), dosage.getText(),
                duration.getText(), instructions.getText());
        PrescriptionFormatter.summary(item); // same checks as on save, so a bad line is refused right away
        if (model.size() >= PrescriptionFormatter.MAX_ITEMS)
            throw new BusinessRuleException("Une ordonnance ne peut pas dépasser "
                    + PrescriptionFormatter.MAX_ITEMS + " médicaments.");
        model.addElement(item);
        for (var field : List.of(medication, dosage, duration, instructions)) field.setText("");
        medication.requestFocusInWindow();
    }

    private void removeSelected() {
        var index = list.getSelectedIndex();
        if (index < 0) throw new BusinessRuleException("Sélectionnez la ligne à retirer.");
        model.remove(index);
    }

    /** The lines entered so far; text typed but not yet added counts as a last line. */
    List<PrescriptionItem> items() {
        if (hasPendingText()) addLine();
        var items = new ArrayList<PrescriptionItem>();
        for (var i = 0; i < model.size(); i++) items.add(model.get(i));
        return items;
    }
}
