package ma.dentalPro.service.clinical;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.consultation.MedicalDocument;
import ma.dentalPro.domain.enums.DocumentType;
import ma.dentalPro.dto.document.request.PrescriptionItem;
import ma.dentalPro.service.clinical.impl.PrescriptionFormatter;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

class PrescriptionFormatterTest {

    private static PrescriptionItem item(String medication) {
        return new PrescriptionItem(medication, "", "", "");
    }

    @Test void linesAreNumberedAndOptionalPartsSkipped() {
        var text = PrescriptionFormatter.format(List.of(
                new PrescriptionItem("Amoxicilline 1 g", "1 comprimé 3 fois par jour", "pendant 7 jours",
                        "À prendre pendant les repas"),
                new PrescriptionItem("  Paracétamol\n500 mg ", null, "", "")));
        assertEquals("1. Amoxicilline 1 g — 1 comprimé 3 fois par jour — pendant 7 jours\n"
                + "   À prendre pendant les repas\n2. Paracétamol 500 mg", text);
    }

    @Test void emptyPrescriptionIsRefused() {
        assertThrows(BusinessRuleException.class, () -> PrescriptionFormatter.format(List.of()));
        assertThrows(BusinessRuleException.class, () -> PrescriptionFormatter.format(null));
    }

    @Test void medicationIsMandatoryAndTheErrorNamesTheLine() {
        var error = assertThrows(BusinessRuleException.class,
                () -> PrescriptionFormatter.format(List.of(item("Doliprane"), item("  "))));
        assertEquals("Ligne 2 : le médicament est obligatoire.", error.getMessage());
    }

    @Test void tooLongFieldsAreRefused() {
        var error = assertThrows(BusinessRuleException.class, () -> PrescriptionFormatter.format(
                List.of(new PrescriptionItem("A", "x".repeat(121), "", ""))));
        assertTrue(error.getMessage().startsWith("Ligne 1 : la posologie dépasse 120"));
    }

    @Test void numberOfLinesAndTotalLengthAreLimited() {
        var many = new ArrayList<PrescriptionItem>();
        for (var i = 0; i <= PrescriptionFormatter.MAX_ITEMS; i++) many.add(item("M" + i));
        assertThrows(BusinessRuleException.class, () -> PrescriptionFormatter.format(many));

        var long15 = new ArrayList<PrescriptionItem>();
        for (var i = 0; i < PrescriptionFormatter.MAX_ITEMS; i++) {
            long15.add(new PrescriptionItem("M".repeat(120), "d".repeat(120), "u".repeat(60), "i".repeat(200)));
        }
        assertThrows(BusinessRuleException.class, () -> PrescriptionFormatter.format(long15));
    }

    @Test void referenceCombinesTypeYearAndPaddedId() {
        var date = LocalDateTime.of(2026, 12, 14, 10, 0);
        assertEquals("ORD-2026-000012", MedicalDocument.reference(DocumentType.PRESCRIPTION, 12L, date));
        assertEquals("CERT-2026-000013", MedicalDocument.reference(DocumentType.CERTIFICATE, 13L, date));
    }
}
