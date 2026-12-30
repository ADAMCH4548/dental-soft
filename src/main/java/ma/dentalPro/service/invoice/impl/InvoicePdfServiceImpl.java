package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.dto.clinic.ClinicInfo;
import java.util.function.Supplier;
import ma.dentalPro.domain.invoice.InvoiceLine;
import ma.dentalPro.domain.invoice.InvoicePdfData;
import ma.dentalPro.service.invoice.api.InvoicePdfService;
import org.apache.pdfbox.pdmodel.PDDocument;

import ma.dentalPro.service.invoice.impl.InvoicePage;
import java.awt.Color;
import static ma.dentalPro.service.invoice.impl.InvoicePage.HEADER_X;
import static ma.dentalPro.service.invoice.impl.InvoicePage.MARGIN;
import static ma.dentalPro.service.invoice.impl.InvoicePage.WIDTH;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** A4 invoice with PDFBox; continues on new pages when there are many lines. */
public class InvoicePdfServiceImpl implements InvoicePdfService {

    private static final Color PRIMARY = new Color(30, 80, 120);
    private static final Color LIGHT_GRAY = new Color(240, 243, 247);
    private static final Color DARK = new Color(45, 55, 65);
    private static final float BOTTOM = 90;

    private final Supplier<ClinicInfo> clinic;

    public InvoicePdfServiceImpl(Supplier<ClinicInfo> clinic) {
        this.clinic = clinic;
    }

    public InvoicePdfServiceImpl(String clinicName, String clinicAddress, String clinicPhone) {
        this(() -> new ClinicInfo(clinicName, clinicAddress, clinicPhone));
    }

    @Override
    public void generateInvoice(InvoicePdfData invoice, Path outputPath) throws IOException {
        if (invoice == null || invoice.items().isEmpty()) {
            throw new IllegalArgumentException("An invoice must contain at least one item.");
        }

        var parent = outputPath.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);

        try (var document = new PDDocument()) {
            var page = new InvoicePage(document);
            try {
                header(page, invoice);
                tableHeader(page);
                for (InvoiceLine line : invoice.items()) {
                    if (page.y() < BOTTOM) {
                        page.next();
                        tableHeader(page);
                    }
                    page.text(page.fit(line.getLabel(), 270), false, 9, DARK, MARGIN + 10);
                    page.text(String.valueOf(line.getQuantity()), false, 9, DARK, MARGIN + 290);
                    page.right(money(line.getUnitPrice(), invoice.currency()), false, 9, MARGIN + 400);
                    page.right(money(line.getLineAmount(), invoice.currency()), false, 9, MARGIN + WIDTH - 8);
                    page.move(-22);
                }
                if (page.y() < BOTTOM + 30) page.next();
                page.move(-12);
                page.text("TOTAL", true, 12, PRIMARY, MARGIN + 290);
                page.right(money(invoice.total(), invoice.currency()), true, 12, MARGIN + WIDTH - 8);
                page.moveTo(55);
                page.text("Merci de votre confiance.", false, 9, DARK, MARGIN);
            } finally {
                page.close();
            }
            document.save(outputPath.toFile());
        }
    }

    private void header(InvoicePage page, InvoicePdfData invoice) throws IOException {
        page.logo();
        page.text(clinic.get().name(), true, 20, PRIMARY, HEADER_X);
        page.move(-18);
        page.text(page.fit(clinic.get().address(), WIDTH - (HEADER_X - MARGIN)), false, 9, DARK, HEADER_X);
        page.move(-14);
        page.text("Téléphone : " + clinic.get().phone(), false, 9, DARK, HEADER_X);
        page.move(-48);
        page.text(invoice.draft() ? "FACTURE (BROUILLON)" : "FACTURE", true, 24, PRIMARY, MARGIN);
        page.move(-24);
        page.text("Facture n° " + invoice.invoiceNumber(), false, 10, DARK, MARGIN);
        page.move(-15);
        page.text("Date : " + DateTimeFormatter.ofPattern("dd/MM/yyyy").format(invoice.issueDate()),
                false, 10, DARK, MARGIN);
        page.move(-30);
        page.rectangle(page.y() - 40, 56, LIGHT_GRAY);
        page.text("Patient : " + invoice.patientName(), true, 11, DARK, MARGIN + 10);
        page.move(-18);
        var address = invoice.patientAddress() == null ? "Non renseignée" : invoice.patientAddress();
        page.text(page.fit("Adresse : " + address, WIDTH - 20), false, 9, DARK, MARGIN + 10);
        page.move(-52);
    }

    private void tableHeader(InvoicePage page) throws IOException {
        page.rectangle(page.y() - 8, 25, PRIMARY);
        page.text("Acte", true, 9, Color.WHITE, MARGIN + 10);
        page.text("Qté", true, 9, Color.WHITE, MARGIN + 290);
        page.text("Prix unitaire", true, 9, Color.WHITE, MARGIN + 335);
        page.text("Montant", true, 9, Color.WHITE, MARGIN + 440);
        page.move(-28);
    }

    private static String money(BigDecimal amount, String currency) {
        var symbols = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.00", symbols).format(amount) + " " + currency;
    }
}
