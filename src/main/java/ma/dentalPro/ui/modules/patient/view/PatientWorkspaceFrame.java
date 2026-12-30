package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import ma.dentalPro.ui.modules.clinical.controller.WaitingRoomController;
import ma.dentalPro.ui.modules.clinical.controller.ConsultationController;
import ma.dentalPro.ui.modules.clinical.controller.AppointmentController;
import ma.dentalPro.ui.modules.clinical.view.AppointmentsView;
import ma.dentalPro.ui.modules.clinical.controller.CatalogController;
import ma.dentalPro.ui.modules.clinical.view.CatalogView;
import ma.dentalPro.ui.modules.admin.AccountController;
import ma.dentalPro.ui.modules.admin.AccountsView;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.layout.AppFooter;
import ma.dentalPro.ui.view.palette.layout.AppHeader;
import ma.dentalPro.ui.view.palette.layout.AppSidebar;
import ma.dentalPro.ui.view.palette.layout.ContextSidebar;

/**
 * Shell plein écran de DentalPro. Le header, les barres latérales et le footer
 * restent fixes tandis que la page métier centrale est remplacée.
 */
public class PatientWorkspaceFrame extends JFrame implements PatientsView.Actions {
    private static final String PATIENTS = "PATIENTS";
    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;
    private final AccountsView accountsView;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;

    public PatientWorkspaceFrame(PatientController controller, UserPrincipal principal) {
        this.controller = controller;
        this.principal = principal;
        this.authService = ApplicationContext.getInstance().getBean(AuthService.class);
        setTitle("DentalPro — Espace de gestion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        boolean manageAccounts = principal.privileges().contains("USER_MANAGE");
        patientsView = manageAccounts ? null : new PatientsView(principal, this);
        accountsView = manageAccounts ? new AccountsView(
                ApplicationContext.getInstance().getBean(AccountController.class), principal) : null;
        content.setBackground(Theme.BACKGROUND);
        if (manageAccounts) content.add(accountsView, "ACCOUNTS");
        else content.add(patientsView, PATIENTS);
        var shell = new JPanel(new BorderLayout());
        shell.setBackground(Theme.BACKGROUND);
        var header = new JPanel(new BorderLayout());
        header.add(new AppHeader(principal, this::handleUserMenu), BorderLayout.NORTH);
        if (principal.role() == RoleType.SECRETAIRE && principal.privileges().contains("APPOINTMENT_READ"))
            header.add(new ma.dentalPro.ui.modules.clinical.view.PatientCallBanner(
                    ApplicationContext.getInstance().getBean(WaitingRoomController.class), principal), BorderLayout.SOUTH);
        shell.add(header, BorderLayout.NORTH);
        sidebar = new AppSidebar(this::navigateMain, manageAccounts, CatalogController.canManage(principal),
                principal.privileges().contains("APPOINTMENT_READ"), principal.privileges());
        shell.add(sidebar, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(contextSidebar, BorderLayout.EAST);
        shell.add(new AppFooter(), BorderLayout.SOUTH);
        setContentPane(shell);
        if (manageAccounts) contextSidebar.setVisible(false);
        else if (principal.privileges().containsAll(java.util.List.of(
                "APPOINTMENT_READ", "INVOICE_READ", "CONSULTATION_READ"))) navigateMain("DAY_VIEW");
        else configurePatientContext();
        sessionTimer = new javax.swing.Timer(30 * 60_000,
                event -> expireSession());
        sessionTimer.setRepeats(false);
        sessionTimer.start();
    }

    @Override public PatientPageDto loadPage(int page, String search) {
        return controller.loadPage(page, search);
    }

    @Override public PatientPageDto loadPage(int page, String search,
                                              ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                              ma.dentalPro.dto.patient.request.SortDirection direction,
                                              ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
        return controller.loadPage(page, search, sortField, direction, groupField);
    }

    @Override public void addPatient() {
        try {
            var doctorId = principal.role() == RoleType.MEDECIN ? principal.id() : null;
            var form = PatientFormPanel.create(
                    doctorId,
                    controller.getAntecedentsDisponibles(),
                    request -> {
                        var created = controller.save(request);
                        notifyPatientChange("Création", created.nomComplet());
                        patientsView.refresh();
                        showPatients();
                    },
                    controller::saveAntecedent,
                    this::showPatients);
            showPage("PATIENT_FORM", form);
            sidebar.select(PATIENTS);
            configureBackContext();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception,
                    "Impossible d’ouvrir le formulaire d’ajout du patient."));
        }
    }

    @Override public void editPatient(long patientId) {
        var form = PatientFormPanel.edit(
                controller.findById(patientId),
                controller.getAntecedentsDisponibles(),
                request -> {
                    var updated = controller.update(request);
                    notifyPatientChange("Modification", updated.nomComplet());
                    patientsView.refresh();
                    showPatients();
                },
                controller::saveAntecedent,
                this::showPatients);
        showPage("PATIENT_FORM", form);
        sidebar.select(PATIENTS);
        configureBackContext();
    }

    @Override public void deletePatient(long patientId) {
        if (Alert.confirm(this, "Supprimer définitivement ce patient et son dossier ?")) {
            var patient = controller.findById(patientId);
            controller.delete(patientId);
            notifyPatientChange("Suppression", patient.nomComplet());
            patientsView.refresh();
        }
    }

    private void notifyPatientChange(String action, String patientName) {
        Alert.info(this, action + " enregistrée pour le patient « " + patientName + " ».");
    }

    @Override public void showDetails(long patientId) {
        var patient = controller.findById(patientId);
        var details = new PatientDetailsPanel(patient,
                this::showPatients, () -> showMedicalRecord(patientId), () -> editPatient(patientId));
        details.addHistoryAction(() -> ma.dentalPro.ui.modules.common.Ui.run(this, () -> {
            showPage("HISTORY", new ma.dentalPro.ui.modules.clinical.view.PatientHistoryView(patientId, patient.nomComplet(), principal));
            configureBackContext();
        }));
        showPage("DETAILS", details);
        configureBackContext();
    }

    @Override public void showMedicalRecord(long patientId) {
        var patient = controller.findById(patientId);
        var app = ApplicationContext.getInstance();
        var visits = new ma.dentalPro.ui.modules.clinical.view.ConsultationsView(
                app.getBean(ma.dentalPro.ui.modules.clinical.controller.ConsultationController.class),
                app.getBean(WaitingRoomController.class),
                app.getBean(ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController.class), principal, patientId);
        showPage("RECORD", new MedicalRecordPanel(patient, this::showPatients,
                () -> editMedicalRecord(patientId), visits));
        configureBackContext();
    }

    private void editMedicalRecord(long patientId) {
        var dossier = controller.getDossierMedical(patientId);
        DossierMedicalFormDialog.show(this, dossier, request -> {
            controller.updateDossierMedical(request);
            showMedicalRecord(patientId);
        });
    }

    private void navigateMain(String page) {
        switch (page) {
            case PATIENTS, "ACCOUNTS" -> showPatients();
            case "INVOICES" -> {
                var app = ApplicationContext.getInstance();
                showPage(page, new ma.dentalPro.ui.modules.invoice.view.InvoicesView(
                        app.getBean(ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController.class), principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "WAITING_ROOM" -> {
                var app = ApplicationContext.getInstance();
                showPage(page, new ma.dentalPro.ui.modules.clinical.view.WaitingRoomView(
                        app.getBean(WaitingRoomController.class), app.getBean(AppointmentController.class),
                        app.getBean(ConsultationController.class), principal, false, () -> {}));
                sidebar.select(page);
                configureBackContext();
            }
            case "CLINIC" -> {
                var app = ApplicationContext.getInstance();
                showPage(page, new ma.dentalPro.ui.modules.admin.ClinicView(
                        app.getBean(ma.dentalPro.ui.modules.admin.ClinicController.class), principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "DAY_VIEW" -> {
                var app = ApplicationContext.getInstance();
                showPage(page, new ma.dentalPro.ui.modules.clinical.view.DashboardView(
                        app.getBean(AppointmentController.class), app.getBean(ConsultationController.class),
                        app.getBean(ma.dentalPro.ui.modules.invoice.controller.api.InvoiceController.class),
                        app.getBean(WaitingRoomController.class), principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "ANALYTICS" -> {
                var app = ApplicationContext.getInstance();
                showPage(page, new ma.dentalPro.ui.modules.analytics.view.AnalyticsView(app.getBean(ma.dentalPro.ui.modules.analytics.controller.AnalyticsController.class), principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "APPOINTMENTS" -> {
                var agenda = ApplicationContext.getInstance().getBean(AppointmentController.class);
                showPage(page, new AppointmentsView(agenda,
                        ApplicationContext.getInstance().getBean(WaitingRoomController.class), principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "CATALOG" -> {
                if (!CatalogController.canManage(principal)) return;
                var catalog = ApplicationContext.getInstance().getBean(CatalogController.class);
                showPage(page, new CatalogView(catalog, principal));
                sidebar.select(page);
                configureBackContext();
            }
            case "PROFILE" -> showCurrentProfile();
            case "DASHBOARD" -> { showPage("DASHBOARD", new ma.dentalPro.ui.modules.m6.view.DashboardView(ApplicationContext.getInstance().getBean(ma.dentalPro.ui.modules.m6.controller.impl.DashboardController.class))); configureBackContext(); }
            case "CHARGES" -> { showPage("CHARGES", new ma.dentalPro.ui.modules.m6.view.ChargeView(ApplicationContext.getInstance().getBean(ma.dentalPro.ui.modules.m6.controller.impl.ChargeController.class))); configureBackContext(); }
            default -> showPatients();
        }
    }

    private void handleUserMenu(String command) {
        if ("LOGOUT".equals(command)) logout();
        else navigateMain(command);
    }

    private void showPatients() {
        if (accountsView != null) {
            cards.show(content, "ACCOUNTS");
            sidebar.select("ACCOUNTS");
            contextSidebar.setVisible(false);
            return;
        }
        patientsView.refresh();
        cards.show(content, PATIENTS);
        sidebar.select(PATIENTS);
        configurePatientContext();
    }

    private void showAntecedents() {
        var view = new AntecedentsView(new AntecedentsView.Actions() {
            @Override public java.util.List<AntecedentDto> load() {
                return controller.getAllAntecedents();
            }
            @Override public void add() {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, null,
                        item -> { controller.saveAntecedent(item); showAntecedents(); });
            }
            @Override public void edit(AntecedentDto item) {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, item,
                        updated -> { controller.updateAntecedent(updated); showAntecedents(); });
            }
            @Override public void delete(AntecedentDto item) {
                if (Alert.confirm(PatientWorkspaceFrame.this,
                        "Supprimer l'antécédent « " + item.libelle() + " » ?")) {
                    controller.deleteAntecedent(item.id());
                    showAntecedents();
                }
            }
            @Override public void back() { showPatients(); }
        });
        showPage("ANTECEDENTS", view);
        configureBackContext();
    }

    private void showCurrentProfile() {
        var profile = new CurrentUserProfilePanel(authService, () -> {
            var updatedPrincipal = authService.getCurrentPrincipal();
            var refreshed = new PatientWorkspaceFrame(controller, updatedPrincipal);
            refreshed.setVisible(true); dispose();
        });
        showPage("PROFILE", profile); sidebar.select("PROFILE"); configureBackContext();
    }

    private void logout() {
        if (!Alert.confirm(this, "Voulez-vous fermer votre session ?")) return;
        sessionTimer.stop();
        authService.logout(); dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void expireSession() {
        Alert.warning(this, "Votre session a expiré. Veuillez vous reconnecter.");
        authService.logout(); dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void configurePatientContext() {
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        var antecedents = Theme.actionButton("Gérer les antécédents", Theme.Symbol.ANTECEDENT, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        refresh.addActionListener(e -> patientsView.refresh());
        contextSidebar.setActions(add, antecedents, refresh);
        contextSidebar.setVisible(true);
    }

    private void configureBackContext() {
        contextSidebar.setVisible(true);
        var back = Theme.actionButton(accountsView == null ? "Retour aux patients" : "Retour aux comptes", Theme.Symbol.BACK, false);
        back.addActionListener(e -> showPatients());
        contextSidebar.setActions(back);
    }

    private void showPage(String name, JPanel panel) {
        for (var previous : content.getComponents()) {
            if (name.equals(previous.getName())) content.remove(previous);
        }
        panel.setName(name);
        content.add(panel, name);
        cards.show(content, name);
        content.revalidate();
        content.repaint();
    }

    private String errorMessage(Throwable error, String fallback) {
        var current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}


