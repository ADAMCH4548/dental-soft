package ma.dentalPro.ui.modules.clinical.view;

import java.awt.*;
import java.util.Vector;
import javax.swing.*;
import ma.dentalPro.dto.consultation.request.ConsultationActRequest;
import ma.dentalPro.dto.consultation.request.ConsultationNotesRequest;
import ma.dentalPro.dto.consultation.response.ConsultationActDto;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import ma.dentalPro.ui.modules.clinical.controller.Privileges;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Clinical notes and performed procedures of one consultation. */
public final class ConsultationDialog extends JDialog {
    private final ConsultationController controller;
    private final UserPrincipal user;
    private ConsultationDto consultation;
    private final JTextArea reason = new JTextArea(2, 50);
    private final JTextArea observations = new JTextArea(4, 50);
    private final JTextArea diagnosis = new JTextArea(3, 50);
    private final JLabel total = new JLabel();
    private final ListTable<ConsultationActDto> acts = new ListTable<>(
            new Column<>("Acte", ConsultationActDto::label),
            new Column<>("Dent / zone", ConsultationActDto::tooth),
            new Column<>("Qté", ConsultationActDto::quantity),
            new Column<>("Prix", a -> Ui.money(a.price())),
            new Column<>("Montant", a -> Ui.money(a.amount())),
            new Column<>("Remarque", ConsultationActDto::remark));

    public static void show(Component parent, ConsultationController controller,
                            UserPrincipal user, ConsultationDto consultation) {
        var dialog = new ConsultationDialog(SwingUtilities.getWindowAncestor(parent), controller, user, consultation);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private ConsultationDialog(Window owner, ConsultationController controller,
                               UserPrincipal user, ConsultationDto consultation) {
        super(owner, "Consultation — " + consultation.patientName() + " — "
                + Theme.formatDateTime(consultation.date()), ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        this.user = user;
        this.consultation = consultation;
        var editable = consultation.isOpen() && consultation.doctorId().equals(user.id())
                && Privileges.has(user, Privileges.CONSULTATION_MANAGE);

        var notes = new JPanel();
        notes.setLayout(new BoxLayout(notes, BoxLayout.Y_AXIS));
        notes.add(area("Motif", reason, consultation.reason(), editable));
        if (Privileges.has(user, Privileges.CONSULTATION_MANAGE)) {
            notes.add(AntecedentAlert.of(controller.antecedents(consultation.patientId(), user)), 0);
            notes.add(area("Observations", observations, consultation.observations(), editable));
            notes.add(area("Diagnostic", diagnosis, consultation.diagnosis(), editable));
        }

        var actButtons = Ui.row(total);
        var bottom = Ui.row();
        if (editable) {
            actButtons.add(Ui.button("Ajouter un acte", Theme.Symbol.ADD, false, this::addAct));
            actButtons.add(Ui.button("Retirer l'acte", Theme.Symbol.DELETE, false, this::removeAct));
            bottom.add(Ui.button("Enregistrer", Theme.Symbol.SAVE, false, () -> {
                save();
                Alert.success(this, "Consultation enregistrée.");
            }));
            bottom.add(Ui.button("Valider la consultation", Theme.Symbol.INSURANCE, true, this::validateIt));
        }
        if (Privileges.has(user, Privileges.CONSULTATION_MANAGE)) {
            bottom.add(Ui.button("Ordonnances et certificats", Theme.Symbol.CERTIFICATE, false,
                    () -> DocumentsDialog.show(this, user, this.consultation)));
        }
        bottom.add(Ui.button("Fermer", Theme.Symbol.CANCEL_ACTION, false, this::dispose));

        var actsPanel = new JPanel(new BorderLayout());
        acts.setPreferredSize(new Dimension(850, 210));
        actsPanel.add(acts, BorderLayout.CENTER);
        actsPanel.add(actButtons, BorderLayout.SOUTH);

        var root = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        root.add(notes, BorderLayout.NORTH);
        root.add(actsPanel, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(940, 760);
        update(consultation);
    }

    private static JComponent area(String title, JTextArea area, String value, boolean editable) {
        area.setText(value);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(editable);
        area.setFont(Theme.font(Font.PLAIN, 14));
        var scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createTitledBorder(title));
        return scroll;
    }

    private void update(ConsultationDto updated) {
        consultation = updated;
        acts.setRows(updated.acts());
        total.setText("Total : " + Ui.money(updated.total()));
    }

    private void save() {
        var request = new ConsultationNotesRequest(reason.getText(), observations.getText(), diagnosis.getText());
        update(controller.saveNotes(consultation.id(), request, user));
    }

    private void addAct() {
        var active = controller.procedures(user).stream().filter(ProcedureDto::active).toList();
        var procedure = new JComboBox<>(new Vector<>(active));
        procedure.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                    boolean selected, boolean focus) {
                var text = value instanceof ProcedureDto p ? p.label() + " — " + Ui.money(p.price()) : "";
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        var quantity = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        var price = new JTextField();
        var tooth = new JTextField();
        var remark = new JTextField(24);
        Ui.form(this, "Ajouter un acte", () -> {
            var item = (ProcedureDto) procedure.getSelectedItem();
            if (item == null) throw new ma.dentalPro.service.shared.exception.BusinessRuleException("Choisissez un acte.");
            var request = new ConsultationActRequest(item.id(), (Integer) quantity.getValue(),
                    Ui.amount(price.getText()), tooth.getText(), remark.getText());
            update(controller.addAct(consultation.id(), request, user));
        }, "Acte", procedure, "Quantité", quantity, "Prix (vide = catalogue)", price,
                "Dent / zone", tooth, "Remarque", remark);
    }

    private void removeAct() {
        update(controller.removeAct(consultation.id(), acts.require().id(), user));
    }

    private void validateIt() {
        if (!Alert.confirm(this, "Valider la consultation ? Elle ne sera plus modifiable.")) return;
        save();
        controller.validate(consultation.id(), user);
        dispose();
    }
}
