package ma.dentalPro.service.analytics.impl;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import ma.dentalPro.dto.analytics.response.RevenueReport;

/**
 * Daily revenue as CSV text for a French Excel: ';' separator, decimal comma, a byte order mark so the
 * accents are read as UTF-8, and Windows line ends. Days without invoice are left out.
 */
public final class RevenueCsv {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final String BOM = "\uFEFF";
    private static final String EOL = "\r\n";

    private RevenueCsv() {}

    public static String format(RevenueReport report) {
        var text = new StringBuilder(BOM).append("Date;Factures;Montant (MAD)").append(EOL);
        for (var day : report.days()) {
            if (day.invoiceCount() == 0) continue;
            text.append(day.day().format(DATE)).append(';').append(day.invoiceCount()).append(';')
                    .append(amount(day.amount())).append(EOL);
        }
        text.append("Total;").append(report.invoiceCount()).append(';').append(amount(report.total())).append(EOL);
        return text.toString();
    }

    private static String amount(BigDecimal value) {
        return value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
