package ma.dentalPro.service.admin;

import ma.dentalPro.dto.clinic.ClinicInfo;
import ma.dentalPro.repository.mySql.clinical.ClinicRepoImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.testsupport.AppTestDb;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClinicSettingsTest {
    @Test void updatesOneClinicAndPreservesTheLastValidSettings() throws Exception {
        try (var db = new AppTestDb()) {
            var defaults = new ClinicInfo("DentalSoft", "", "");
            var service = new ClinicService(new ClinicRepoImpl(db.connection), defaults);
            assertEquals(defaults, service.get());
            service.save(new ClinicInfo("Cabinet", "Rabat", ""));
            var changed = new ClinicInfo("Cabinet Test", "Rabat", "0500000000");
            service.save(changed);
            assertThrows(BusinessRuleException.class, () -> service.save(new ClinicInfo(" ", "", "")));
            assertEquals(changed, new ClinicService(new ClinicRepoImpl(db.connection), defaults).get());
        }
    }
}
