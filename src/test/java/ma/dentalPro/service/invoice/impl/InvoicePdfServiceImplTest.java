package ma.dentalPro.service.invoice.impl;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.domain.invoice.InvoicePdfData;
import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InvoicePdfServiceImplTest {

    @Test void invoiceIsWrittenWithTheLogo(@TempDir Path folder) throws Exception {
        var service = new InvoicePdfServiceImpl("Cabinet Test", "12 rue des Fleurs, Casablanca", "0522000000");
        var line = new InvoiceLine(1L, 1L, 1L, "Détartrage", 1, new BigDecimal("300.00"), new BigDecimal("300.00"));
        var invoice = new InvoicePdfData("F-2026-0001", LocalDate.of(2026, 12, 15), false, "Sara Alaoui",
                "Casablanca", List.of(line), new BigDecimal("300.00"), "MAD");
        var file = folder.resolve("facture.pdf");

        service.generateInvoice(invoice, file);

        assertTrue(Files.size(file) > 1000);
        try (var pdf = Loader.loadPDF(file.toFile())) {
            assertTrue(pdf.getPage(0).getResources().getXObjectNames().iterator().hasNext(),
                    "le logo doit figurer sur la facture");
        }
    }
}
