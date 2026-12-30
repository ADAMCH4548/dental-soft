package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import java.awt.*;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.domain.enums.DocumentType;
import ma.dentalPro.dto.document.request.CertificateRequest;
import ma.dentalPro.dto.document.request.PrescriptionRequest;
import ma.dentalPro.dto.document.response.MedicalDocumentDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.clinical.controller.DocumentController;
import ma.dentalPro.ui.modules.clinical.controller.Privileges;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Prescriptions and certificates of one consultation. */
public final class DocumentsDialog {

    private DocumentsDialog() {}

    public static void show(Component parent, UserPrincipal user, ConsultationDto consultation) {
        var controller = ApplicationContext.getInstance().getBean(DocumentController.class);
        var table = new ListTable<MedicalDocumentDto>(
                new Column<>("N°", MedicalDocumentDto::reference),
                new Column<>("Type", d -> d.type() == DocumentType.PRESCRIPTION ? "Ordonnance" : "Certificat"),
                new Column<>("Date", d -> Theme.formatDateTime(d.createdAt())),
                new Column<>("Contenu", MedicalDocumentDto::content),
                new Column<>("Repos (jours)", MedicalDocumentDto::restDays));
        Runnable refresh = () -> table.setRows(controller.findByConsultation(consultation.id(), user));

        var dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                "Documents — " + consultation.patientName(), Dialog.ModalityType.APPLICATION_MODAL);
        var actions = Ui.row();
        var consultations = ApplicationContext.getInstance().getBean(ConsultationController.class);
        if (consultation.doctorId().equals(user.id()) && Privileges.has(user, Privileges.CONSULTATION_MANAGE)) {
            actions.add(Ui.button("Nouvelle ordonnance", Theme.Symbol.PRESCRIPTION, true, () -> {
                var editor = new PrescriptionEditor();
                Ui.form(table, "Nouvelle ordonnance", () -> {
                    controller.createPrescription(consultation.id(), new PrescriptionRequest(editor.items()), user);
                    refresh.run();
                }, "Antécédents", AntecedentAlert.of(consultations.antecedents(consultation.patientId(), user)),
                        "Médicaments", editor);
            }));
            actions.add(Ui.button("Nouveau certificat", Theme.Symbol.CERTIFICATE, false, () -> {
                var days = new JSpinner(new SpinnerNumberModel(1, 0, 90, 1));
                var remarks = new JTextField(30);
                Ui.form(table, "Nouveau certificat", () -> {
                    controller.createCertificate(consultation.id(), new CertificateRequest((Integer) days.getValue(), remarks.getText()), user);
                    refresh.run();
                }, "Jours de repos", days, "Remarques", remarks);
            }));
        }
        actions.add(Ui.button("Consulter", Theme.Symbol.DETAILS, false, () -> {
            var document = table.require();
            var text = new JTextArea(document.content(), 12, 50);
            text.setEditable(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setCaretPosition(0);
            JOptionPane.showMessageDialog(dialog, new JScrollPane(text), document.reference(),
                    JOptionPane.PLAIN_MESSAGE);
        }));
        refresh.run();
        table.setPreferredSize(new Dimension(800, 300));
        actions.add(Ui.button("Exporter en PDF", Theme.Symbol.SAVE, false, () -> {
            var document = table.require();
            var path = Ui.choosePdf(table, (document.type() == DocumentType.PRESCRIPTION
                    ? "ordonnance-" : "certificat-") + document.id());
            if (path == null) return;
            controller.exportPdf(document.id(), path, user);
            Alert.success(table, "Document enregistré :\n" + path.toAbsolutePath());
        }));
        refresh.run();
        table.setPreferredSize(new Dimension(800, 300));
        dialog.add(table, BorderLayout.CENTER);
        dialog.add(actions, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
