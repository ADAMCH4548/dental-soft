package ma.dentalPro.service.invoice.api;

import ma.dentalPro.domain.invoice.InvoicePdfData;

import java.io.IOException;
import java.nio.file.Path;

public interface InvoicePdfService {

    void generateInvoice(InvoicePdfData invoice, Path outputPath) throws IOException;
}
