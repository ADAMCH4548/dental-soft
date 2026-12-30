package ma.dentalPro.service.admin;

import ma.dentalPro.dto.account.request.NewAccountRequest;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.AuthRequest;
import ma.dentalPro.dto.security.authentication.AuthResult;
import ma.dentalPro.repository.mySql.security.*;
import ma.dentalPro.service.security.authentication.impl.*;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.testsupport.AppTestDb;
import ma.dentalPro.ui.modules.patient.controller.impl.PatientControllerImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountAndPermissionTest {
    private AppTestDb db;
    private AccountService accounts;
    private AuthServiceImpl auth;

    private final String password = "Test!" + java.util.UUID.randomUUID() + "1a";

    @BeforeEach void setUp() throws Exception {
        db = new AppTestDb();
        var encoder = new BCryptPasswordEncoder();
        var repo = new AccountRepoImpl(db.connection);
        accounts = new AccountService(repo, encoder, new JdbcTransactionManager(db.connection));
        auth = new AuthServiceImpl(new UserRepoImpl(db.connection), new RoleRepoImpl(db.connection),
                new LoginFormValidatorImpl(), encoder);
    }

    @AfterEach void tearDown() throws Exception { db.close(); }

    private NewAccountRequest secretary(String login) {
        return new NewAccountRequest("Test", "Sara", login + "@x.ma", login, password, RoleType.SECRETAIRE, "", "");
    }

    private long idOf(String login) {
        return accounts.findAll().stream().filter(a -> a.login().equals(login)).findFirst().orElseThrow().id();
    }

    @Test void createsAccountAndRefusesDuplicatesAndShortPasswords() {
        accounts.create(secretary("new.sec"));
        assertTrue(accounts.findAll().stream().anyMatch(a -> a.login().equals("new.sec") && a.active()));
        assertThrows(BusinessRuleException.class, () -> accounts.create(secretary("new.sec")));
        assertThrows(BusinessRuleException.class, () -> accounts.resetPassword(idOf("new.sec"), "court"));
    }

    @Test void doctorNeedsSpecialityAndOrderNumber() {
        var doctor = new NewAccountRequest("A", "B", "d@x.ma", "dr.b", password, RoleType.MEDECIN, "", "");
        assertThrows(BusinessRuleException.class, () -> accounts.create(doctor));
    }

    @Test void administratorCannotBeDeactivated() {
        assertThrows(BusinessRuleException.class, () -> accounts.setActive(idOf("admin.omar"), false));
    }

    @Test void administratorHasNoPatientAccess() {
        accounts.resetPassword(idOf("admin.omar"), password);
        AuthResult result = auth.authenticate(new AuthRequest("admin.omar", password));
        assertTrue(result.isSuccess());
        var privileges = result.getPrincipal().privileges();
        assertTrue(privileges.contains("USER_MANAGE"));
        assertTrue(privileges.stream().noneMatch(p -> p.startsWith("PATIENT_") || p.startsWith("MEDICAL_")));

        var patients = new PatientControllerImpl(null, null, null, null, auth);
        assertThrows(BusinessRuleException.class, () -> patients.loadPage(0, ""));
        assertThrows(BusinessRuleException.class, () -> patients.findById(1L));
        assertThrows(BusinessRuleException.class, () -> patients.delete(1L));
    }

    @Test void deactivatedAccountCannotLogIn() {
        accounts.resetPassword(idOf("amina.secretariat"), password);
        assertTrue(auth.authenticate(new AuthRequest("amina.secretariat", password)).isSuccess());
        auth.logout();
        accounts.setActive(idOf("amina.secretariat"), false);
        var result = auth.authenticate(new AuthRequest("amina.secretariat", password));
        assertFalse(result.isSuccess());
    }

    @Test void newDoctorCanSignInButCannotManageAccounts() {
        accounts.create(new NewAccountRequest("Test", "Salma", "salma@example.org", "dr.salma",
                password, RoleType.MEDECIN, "Orthodontie", "TEST-902"));
        var principal = auth.authenticate(new AuthRequest("dr.salma", password)).getPrincipal();
        assertNotNull(principal);
        assertEquals(RoleType.MEDECIN, principal.role());
        assertTrue(principal.privileges().contains("PATIENT_READ"));
        var controller = new ma.dentalPro.ui.modules.admin.AccountController(accounts);
        assertThrows(BusinessRuleException.class, () -> controller.findAll(principal));
    }
}
