package ma.dentalPro.ui.modules.invoice.controller.impl;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.Sexe;
import ma.dentalPro.dto.invoice.response.InvoiceLineDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.invoice.exception.InvoiceAccessDeniedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import static ma.dentalPro.ui.modules.invoice.controller.impl.InvoiceControllerImpl.INVOICE_CREATE;
import static ma.dentalPro.ui.modules.invoice.controller.impl.InvoiceControllerImpl.INVOICE_READ;
import static ma.dentalPro.ui.modules.invoice.controller.impl.InvoiceControllerImpl.INVOICE_VALIDATE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceControllerImplTest {

    private StubInvoiceService service;
    private InvoiceControllerImpl controller;

    @BeforeEach
    void setUp() {
        service = new StubInvoiceService();
        controller = new InvoiceControllerImpl(service);
    }

    private static UserPrincipal user(long id, String... privileges) {
        return new UserPrincipal(
                id, "Amina", "amina@dentalpro.ma", "amina.secretariat",
                RoleType.SECRETAIRE, Sexe.Femme,
                List.of(privileges), null, null);
    }

    private static final LocalDate DAY = LocalDate.of(2026, 11, 19);

    @Test
    void constructorRejectsNullService() {
        assertThrows(IllegalArgumentException.class,
                () -> new InvoiceControllerImpl(null));
    }

    // --- allowed calls ----------------------------------------------------

    @Test
    void createPassesTheConnectedUserIdAsAuthor() {
        var result = controller.createFromConsultation(10L, user(3, INVOICE_CREATE));

        assertSame(StubInvoiceService.INVOICE, result);
        assertEquals(3L, service.lastAuthorId);
    }

    @Test
    void readOperationsDelegateWhenUserCanRead() {
        var reader = user(3, INVOICE_READ);

        assertSame(StubInvoiceService.INVOICE, controller.findById(1L, reader));
        assertSame(StubInvoiceService.INVOICE, controller.findByNumber("N", reader));
        assertSame(StubInvoiceService.INVOICE, controller.findByConsultationId(10L, reader));
        assertEquals(1, controller.findAll(reader).size());
        assertEquals(1, controller.findByPatientId(7L, reader).size());
        assertEquals(1, controller.findByDateRange(DAY, DAY, reader).size());

        assertEquals(
                List.of("findById", "findByNumber", "findByConsultationId",
                        "findAll", "findByPatientId", "findByDateRange"),
                service.calls);
    }

    @Test
    void getLinesReturnsTheLinesOfTheInvoice() {
        List<InvoiceLineDto> lines = controller.getLines(1L, user(3, INVOICE_READ));

        assertEquals(1, lines.size());
        assertEquals("Filling", lines.get(0).label());
    }

    @Test
    void validateDelegatesWhenUserCanValidate() {
        assertSame(StubInvoiceService.INVOICE,
                controller.validate(1L, user(3, INVOICE_VALIDATE)));
        assertEquals(List.of("validate"), service.calls);
    }

    // --- denied calls -----------------------------------------------------

    @Test
    void everyOperationRefusesAMissingUser() {
        assertDeniedForEach(null);
    }

    @Test
    void everyOperationRefusesAUserWithoutAnyInvoicePrivilege() {
        assertDeniedForEach(user(3, "PATIENT_READ", "PROFILE_SELF_MANAGE"));
    }

    @Test
    void everyOperationRefusesAUserWithANullPrivilegeList() {
        UserPrincipal noList = new UserPrincipal(
                3L, "A", "a@x", "a", RoleType.SECRETAIRE, Sexe.Femme,
                null, null, null);

        assertDeniedForEach(noList);
    }

    @Test
    void privilegesAreCheckedPerOperation() {
        UserPrincipal readerOnly = user(3, INVOICE_READ);
        UserPrincipal creatorOnly = user(3, INVOICE_CREATE);
        UserPrincipal validatorOnly = user(3, INVOICE_VALIDATE);

        assertThrows(InvoiceAccessDeniedException.class,
                () -> controller.createFromConsultation(10L, readerOnly));
        assertThrows(InvoiceAccessDeniedException.class,
                () -> controller.validate(1L, readerOnly));
        assertThrows(InvoiceAccessDeniedException.class,
                () -> controller.findById(1L, creatorOnly));
        assertThrows(InvoiceAccessDeniedException.class,
                () -> controller.findById(1L, validatorOnly));

        assertTrue(service.calls.isEmpty());
    }

    private void assertDeniedForEach(UserPrincipal principal) {
        List<Consumer<UserPrincipal>> operations = List.of(
                p -> controller.createFromConsultation(10L, p),
                p -> controller.findById(1L, p),
                p -> controller.findByNumber("N", p),
                p -> controller.findByConsultationId(10L, p),
                p -> controller.findAll(p),
                p -> controller.findByPatientId(7L, p),
                p -> controller.findByDateRange(DAY, DAY, p),
                p -> controller.getLines(1L, p),
                p -> controller.validate(1L, p));

        for (Consumer<UserPrincipal> operation : operations) {
            assertThrows(InvoiceAccessDeniedException.class,
                    () -> operation.accept(principal));
        }

        assertTrue(service.calls.isEmpty(),
                "the service must not be reached: " + service.calls);
    }
}
