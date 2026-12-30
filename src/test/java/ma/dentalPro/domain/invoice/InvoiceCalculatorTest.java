package ma.dentalPro.domain.invoice;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InvoiceCalculatorTest {

    @Test
    void lineAmountMultipliesQuantityByUnitPrice() {
        assertEquals(
                new BigDecimal("300.00"),
                InvoiceCalculator.lineAmount(2, new BigDecimal("150.00"))
        );
    }

    @Test
    void lineAmountKeepsScaleTwo() {
        BigDecimal amount =
                InvoiceCalculator.lineAmount(3, new BigDecimal("10"));

        assertEquals(2, amount.scale());
        assertEquals(new BigDecimal("30.00"), amount);
    }

    @Test
    void lineAmountRoundsHalfUp() {
        // 3 x 0.335 = 1.005 -> 1.01
        assertEquals(
                new BigDecimal("1.01"),
                InvoiceCalculator.lineAmount(3, new BigDecimal("0.335"))
        );
    }

    @Test
    void lineAmountAllowsZeroPrice() {
        assertEquals(
                new BigDecimal("0.00"),
                InvoiceCalculator.lineAmount(4, BigDecimal.ZERO)
        );
    }

    @Test
    void lineAmountRejectsNonPositiveQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> InvoiceCalculator.lineAmount(0, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class,
                () -> InvoiceCalculator.lineAmount(-1, BigDecimal.TEN));
    }

    @Test
    void lineAmountRejectsNegativeOrMissingPrice() {
        assertThrows(IllegalArgumentException.class,
                () -> InvoiceCalculator.lineAmount(
                        1, new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class,
                () -> InvoiceCalculator.lineAmount(1, null));
    }

    @Test
    void buildLineFillsEveryFieldExceptIds() {
        InvoiceLine line = InvoiceCalculator.buildLine(
                7L, "Filling", 2, new BigDecimal("150.00"));

        assertEquals(7L, line.getConsultationProcedureId());
        assertEquals("Filling", line.getLabel());
        assertEquals(2, line.getQuantity());
        assertEquals(new BigDecimal("150.00"), line.getUnitPrice());
        assertEquals(new BigDecimal("300.00"), line.getLineAmount());
        assertNull(line.getId());
        assertNull(line.getInvoiceId());
    }

    @Test
    void totalSumsLineAmounts() {
        List<InvoiceLine> lines = List.of(
                InvoiceCalculator.buildLine(
                        1L, "Filling", 2, new BigDecimal("150.00")),
                InvoiceCalculator.buildLine(
                        2L, "Crown", 1, new BigDecimal("500.00")),
                InvoiceCalculator.buildLine(
                        3L, "Polish", 1, new BigDecimal("49.99"))
        );

        assertEquals(new BigDecimal("849.99"), InvoiceCalculator.total(lines));
    }

    @Test
    void totalOfNothingIsZeroWithScaleTwo() {
        assertEquals(new BigDecimal("0.00"), InvoiceCalculator.total(List.of()));
        assertEquals(new BigDecimal("0.00"), InvoiceCalculator.total(null));
    }

    @Test
    void totalAvoidsFloatingPointDrift() {
        // 0.1 + 0.2 is the classic double failure; BigDecimal must give 0.30.
        List<InvoiceLine> lines = List.of(
                InvoiceCalculator.buildLine(
                        1L, "A", 1, new BigDecimal("0.10")),
                InvoiceCalculator.buildLine(
                        2L, "B", 1, new BigDecimal("0.20"))
        );

        assertEquals(new BigDecimal("0.30"), InvoiceCalculator.total(lines));
    }
}
