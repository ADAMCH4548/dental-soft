package ma.dentalPro.ui.modules.admin;

import javax.swing.*;
import ma.dentalPro.dto.account.request.NewAccountRequest;
import ma.dentalPro.dto.account.response.AccountDto;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class AccountsView extends JPanel {
    private final AccountController controller;
    private final UserPrincipal user;
    private final ListTable<AccountDto> table = new ListTable<>(
            new Column<>("Nom", AccountDto::nom),
            new Column<>("Prénom", AccountDto::prenom),
            new Column<>("Login", AccountDto::login),
            new Column<>("Email", AccountDto::email),
            new Column<>("Rôle", AccountDto::role),
            new Column<>("Actif", a -> a.active() ? "Oui" : "Non"));

    public AccountsView(AccountController controller, UserPrincipal user) {
        this.controller = controller;
        this.user = user;
        var actions = Ui.row(
                Ui.button("Nouveau compte", Theme.Symbol.ADD, true, this::create),
                Ui.button("Modifier", Theme.Symbol.EDIT, false, this::edit),
                Ui.button("Réinitialiser le mot de passe", Theme.Symbol.PASSWORD, false, this::reset),
                Ui.button("Activer / désactiver", Theme.Symbol.SETTINGS, false, this::toggle));
        Ui.layout(this, "Comptes du personnel", Theme.Symbol.SEX, Ui.row(), table, actions);
        refresh();
    }

    private void refresh() { table.setRows(controller.findAll(user)); }

    private void create() {
        var nom = new JTextField(24);
        var prenom = new JTextField();
        var email = new JTextField();
        var login = new JTextField();
        var password = new JPasswordField();
        var role = new JComboBox<>(RoleType.values());
        role.setSelectedItem(RoleType.SECRETAIRE);
        var speciality = new JTextField();
        var order = new JTextField();
        Runnable doctorFields = () -> {
            var doctor = role.getSelectedItem() == RoleType.MEDECIN;
            speciality.setEnabled(doctor);
            order.setEnabled(doctor);
        };
        role.addActionListener(e -> doctorFields.run());
        doctorFields.run();
        Ui.form(this, "Nouveau compte", () -> {
            controller.create(new NewAccountRequest(nom.getText(), prenom.getText(), email.getText(), login.getText(),
                    new String(password.getPassword()), (RoleType) role.getSelectedItem(),
                    speciality.getText(), order.getText()), user);
            refresh();
        }, "Nom", nom, "Prénom", prenom, "Email", email, "Login", login, "Mot de passe initial", password,
                "Rôle", role, "Spécialité", speciality, "Numéro d'ordre", order);
    }

    private void edit() {
        var account = table.require();
        var nom = new JTextField(account.nom(), 24);
        var prenom = new JTextField(account.prenom());
        var email = new JTextField(account.email());
        Ui.form(this, "Modifier le compte — " + account.login(), () -> {
            controller.update(account.id(), nom.getText(), prenom.getText(), email.getText(), user);
            refresh();
        }, "Nom", nom, "Prénom", prenom, "Email", email);
    }

    private void reset() {
        var account = table.require();
        var password = new JPasswordField(24);
        Ui.form(this, "Nouveau mot de passe — " + account.login(), () -> {
            controller.resetPassword(account.id(), new String(password.getPassword()), user);
            Alert.success(this, "Mot de passe modifié.");
        }, "Mot de passe initial", password);
    }

    private void toggle() {
        var account = table.require();
        var action = account.active() ? "Désactiver" : "Activer";
        if (Alert.confirm(this, action + " le compte " + account.login() + " ?")) {
            controller.setActive(account.id(), !account.active(), user);
            refresh();
        }
    }
}
