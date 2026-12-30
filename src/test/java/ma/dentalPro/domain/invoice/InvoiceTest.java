package ma.dentalPro.domain.invoice;

import ma.dentalPro.domain.enums.InvoiceStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceTest {

    @Test
    void newInvoiceHasNoLines() {
        assertTrue(new Invoice().getLines().isEmpty());
    }

    @Test
    void addLineIgnoresNull() {
        Invoice invoice = new Invoice();
        InvoiceLine line = new InvoiceLine();

        invoice.addLine(line);
        invoice.addLine(null);

        assertEquals(1, invoice.getLines().size());
        assertSame(line, invoice.getLines().get(0));
    }

    @Test
    void setLinesReplacesExistingLinesAndSkipsNulls() {
        Invoice invoice = new Invoice();
        invoice.addLine(new InvoiceLine());

        InvoiceLine kept = new InvoiceLine();
        List<InvoiceLine> input = new ArrayList<>();
        input.add(kept);
        input.add(null);

        invoice.setLines(input);

        assertEquals(1, invoice.getLines().size());
        assertSame(kept, invoice.getLines().get(0));
    }

    @Test
    void setLinesWithNullClearsLines() {
        Invoice invoice = new Invoice();
        invoice.addLine(new InvoiceLine());

        invoice.setLines(null);

        assertTrue(invoice.getLines().isEmpty());
    }

    @Test
    void linesCannotBeModifiedFromOutside() {
        Invoice invoice = new Invoice();

        assertThrows(UnsupportedOperationException.class,
                () -> invoice.getLines().add(new InvoiceLine()));
    }

    @Test
    void constructorCopiesTheGivenLines() {
        List<InvoiceLine> source = new ArrayList<>();
        source.add(new InvoiceLine());

        Invoice invoice = new Invoice(
                1L, "INV-2026-000001", 2L, null, null,
                InvoiceStatus.DRAFT, 3L, null, source);

        source.clear();

        assertEquals(1, invoice.getLines().size());
    }

    @Test
    void statusHelpersFollowTheStatus() {
        Invoice invoice = new Invoice();

        invoice.setStatus(InvoiceStatus.DRAFT);
        assertTrue(invoice.isDraft());
        assertFalse(invoice.isValidated());

        invoice.setStatus(InvoiceStatus.VALIDATED);
        assertFalse(invoice.isDraft());
        assertTrue(invoice.isValidated());
    }

    @Test
    void helpersAreFalseWhenStatusIsUnknown() {
        Invoice invoice = new Invoice();

        assertFalse(invoice.isDraft());
        assertFalse(invoice.isValidated());
    }
}
