package ma.dentalPro.service.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.dto.analytics.response.RevenueReport;
import ma.dentalPro.service.analytics.impl.RevenueCsv;
import org.junit.jupiter.api.Test;

class RevenueCsvTest {

    private static RevenueReport report(DailyRevenue... days) {
        var total = BigDecimal.ZERO;
        var count = 0;
        for (var d : days) {
            total = total.add(d.amount());
            count += d.invoiceCount();
        }
        return new RevenueReport(days[0].day(), days[days.length - 1].day(), total, count,
                BigDecimal.ZERO, null, BigDecimal.ZERO, List.of(days), List.of());
    }

    @Test void oneLinePerInvoicedDayThenTheTotal() {
        var text = RevenueCsv.format(report(
                new DailyRevenue(LocalDate.of(2026, 12, 1), 1, new BigDecimal("300.00")),
                new DailyRevenue(LocalDate.of(2026, 12, 2), 0, new BigDecimal("0.00")),
                new DailyRevenue(LocalDate.of(2026, 12, 3), 2, new BigDecimal("1234.5"))));

        assertEquals("\uFEFFDate;Factures;Montant (MAD)\r\n"
                + "01/12/2026;1;300,00\r\n"
                + "03/12/2026;2;1234,50\r\n"
                + "Total;3;1534,50\r\n", text);
    }

    @Test void aPeriodWithoutInvoicesStillHasHeaderAndTotal() {
        var text = RevenueCsv.format(report(new DailyRevenue(LocalDate.of(2026, 12, 1), 0, BigDecimal.ZERO)));

        assertEquals("\uFEFFDate;Factures;Montant (MAD)\r\nTotal;0;0,00\r\n", text);
    }
}
