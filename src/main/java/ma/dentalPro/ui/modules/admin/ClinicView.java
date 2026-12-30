package ma.dentalPro.ui.modules.admin;

import ma.dentalPro.dto.clinic.ClinicInfo;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

import javax.swing.*;
import java.awt.*;

/** Header printed on invoices, prescriptions and certificates. */
public class ClinicView extends JPanel {
    public ClinicView(ClinicController controller, UserPrincipal user) {
        var info = controller.get(user);
        var name = new JTextField(info.name(), 36);
        var address = new JTextField(info.address(), 36);
        var phone = new JTextField(info.phone(), 36);
        var fields = new JPanel(new GridLayout(0, 1, 0, 6));
        fields.setOpaque(false);
        for (var item : new Object[][]{{"Nom du cabinet", name}, {"Adresse", address}, {"Téléphone", phone}}) {
            fields.add(new JLabel((String) item[0]));
            fields.add((Component) item[1]);
        }
        var holder = new JPanel(new FlowLayout(FlowLayout.LEFT));
        holder.setOpaque(false);
        holder.add(fields);
        var actions = Ui.row(Ui.button("Enregistrer", Theme.Symbol.SAVE, true, () -> {
            controller.save(new ClinicInfo(name.getText(), address.getText(), phone.getText()), user);
            Alert.success(this, "Informations du cabinet enregistrées.");
        }));
        Ui.layout(this, "Informations du cabinet", Theme.Symbol.SETTINGS, Ui.row(), holder, actions);
    }
}
