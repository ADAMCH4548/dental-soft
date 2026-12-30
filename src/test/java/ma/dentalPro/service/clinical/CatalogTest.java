package ma.dentalPro.service.clinical;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.mySql.clinical.ProcedureRepoImpl;
import ma.dentalPro.repository.mySql.security.RoleRepoImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.testsupport.AppTestDb;
import ma.dentalPro.ui.modules.clinical.controller.CatalogController;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class CatalogTest {
    private AppTestDb db;
    private CatalogController catalog;
    private UserPrincipal doctor;

    @BeforeEach void open() throws Exception {
        db = new AppTestDb();
        catalog = new CatalogController(new CatalogService(new ProcedureRepoImpl(db.connection)));
        doctor = principal(RoleType.MEDECIN);
    }

    private UserPrincipal principal(RoleType type) {
        var role = new RoleRepoImpl(db.connection).findByType(type);
        return new UserPrincipal(1L, "Test", null, "test", type, null, role.getPrivileges(), null, null);
    }

    @AfterEach void close() throws Exception { db.close(); }

    @Test void createsUpdatesAndDisablesAnAct() {
        assertEquals(5, catalog.procedures(doctor).size());
        catalog.saveProcedure(new ProcedureRequest(null, " Test ", " Description ", BigDecimal.TEN, true), doctor);
        var item = catalog.procedures(doctor).stream().filter(p -> p.label().equals("Test")).findFirst().orElseThrow();
        assertEquals("Description", item.description());
        catalog.saveProcedure(new ProcedureRequest(item.id(), "Test", null, new BigDecimal("20.25"), false), doctor);
        var updated = catalog.procedures(doctor).stream().filter(p -> p.id().equals(item.id())).findFirst().orElseThrow();
        assertFalse(updated.active());
        assertEquals(new BigDecimal("20.25"), updated.price());
        assertEquals(6, catalog.procedures(doctor).size());
    }

    @Test void rejectsInvalidActsAndDuplicates() {
        for (var request : List.of(
                new ProcedureRequest(null, " ", null, BigDecimal.ONE, true),
                new ProcedureRequest(null, " consultation ", null, BigDecimal.ONE, true),
                new ProcedureRequest(null, "Acte", null, BigDecimal.ONE.negate(), true),
                new ProcedureRequest(null, "Acte", null, null, true),
                new ProcedureRequest(999L, "Acte", null, BigDecimal.ONE, true))) {
            assertThrows(BusinessRuleException.class, () -> catalog.saveProcedure(request, doctor));
        }
        assertEquals(5, catalog.procedures(doctor).size());
    }

    @Test void restrictsCatalogToDoctors() {
        for (var type : List.of(RoleType.ADMIN, RoleType.SECRETAIRE)) {
            var other = principal(type);
            assertThrows(BusinessRuleException.class, () -> catalog.procedures(other));
            assertThrows(BusinessRuleException.class, () -> catalog.saveProcedure(
                    new ProcedureRequest(null, "Acte", null, BigDecimal.ONE, true), other));
        }
    }
}
