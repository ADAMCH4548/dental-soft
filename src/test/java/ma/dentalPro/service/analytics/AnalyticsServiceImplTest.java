package ma.dentalPro.service.analytics;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.analytics.ActivityCounts;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.repository.api.analytics.AnalyticsRepo;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.service.analytics.impl.AnalyticsServiceImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnalyticsServiceImplTest {

    /** Returns what the test gives it and remembers the last question it was asked. */
    private static final class FakeRepo implements AnalyticsRepo {
        List<DailyRevenue> days = List.of();
        ActivityCounts counts = new ActivityCounts(0, 0, 0, null);
        LocalDateTime from, to;
        Long doctorId;
        int limit;

        @Override public List<DailyRevenue> revenueByDay(LocalDateTime from, LocalDateTime to, Long doctorId) {
            remember(from, to, doctorId);
            return days;
        }
        @Override public List<DoctorRevenue> revenueByDoctor(LocalDateTime from, LocalDateTime to, Long doctorId) {
            remember(from, to, doctorId);
            return List.of(new DoctorRevenue(2L, "Dr Amine Dentiste", 1, new BigDecimal("100.00")));
        }
        @Override public List<ProcedureRevenue> revenueByProcedure(LocalDateTime from, LocalDateTime to,
                                                                    Long doctorId, int limit) {
            remember(from, to, doctorId);
            this.limit = limit;
            return List.of();
        }
        @Override public ActivityCounts activity(LocalDateTime from, LocalDateTime to, Long doctorId) {
            remember(from, to, doctorId);
            return counts;
        }
        private void remember(LocalDateTime from, LocalDateTime to, Long doctorId) {
            this.from = from;
            this.to = to;
            this.doctorId = doctorId;
        }
    }

    private final FakeRepo repo = new FakeRepo();
    private final AnalyticsServiceImpl service = new AnalyticsServiceImpl(repo, new ReferenceRepo() {
        @Override public List<Choice> doctors() { return List.of(new Choice(2L, "Dr Amine Dentiste")); }
        @Override public List<Choice> patients() { return List.of(); }
        @Override public List<String> antecedents(Long patientId) { return List.of(); }
        @Override public Optional<Long> medicalRecordId(Long patientId) { return Optional.empty(); }
    });

    private static DailyRevenue day(String date, int count, String amount) {
        return new DailyRevenue(LocalDate.parse(date), count, new BigDecimal(amount));
    }

    @Test void everyDayOfThePeriodIsListedWithZeroWhenNothingWasInvoiced() {
        repo.days = List.of(day("2026-12-02", 2, "700.00"));
        var report = service.revenue(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4), null);

        assertEquals(4, report.days().size());
        assertEquals(0, report.days().get(0).invoiceCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(report.days().get(0).amount()));
        assertEquals(LocalDate.of(2026, 12, 4), report.days().get(3).day());
        assertEquals(2, report.days().get(1).invoiceCount());
    }

    @Test void totalsAverageAndBestDay() {
        repo.days = List.of(day("2026-12-01", 1, "300.00"), day("2026-12-03", 2, "900.50"));
        var report = service.revenue(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), null);

        assertEquals(new BigDecimal("1200.50"), report.total());
        assertEquals(3, report.invoiceCount());
        assertEquals(new BigDecimal("400.17"), report.averageInvoice());
        assertEquals(LocalDate.of(2026, 12, 3), report.bestDay());
        assertEquals(new BigDecimal("900.50"), report.bestDayAmount());
    }

    @Test void aPeriodWithoutInvoicesHasNoBestDayAndAZeroAverage() {
        var report = service.revenue(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), null);

        assertEquals(new BigDecimal("0.00"), report.total());
        assertEquals(0, report.invoiceCount());
        assertEquals(new BigDecimal("0.00"), report.averageInvoice());
        assertNull(report.bestDay());
    }

    @Test void monthsAreSummedAndIncludeEmptyMonths() {
        repo.days = List.of(day("2026-11-30", 1, "100.00"), day("2026-12-01", 2, "250.00"),
                day("2026-12-31", 1, "50.00"));
        var report = service.revenue(LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), null);

        assertEquals(3, report.months().size());
        assertEquals(YearMonth.of(2026, 11), report.months().get(0).month());
        assertEquals(new BigDecimal("100.00"), report.months().get(0).amount());
        assertEquals(3, report.months().get(1).invoiceCount());
        assertEquals(new BigDecimal("300.00"), report.months().get(1).amount());
        assertEquals(0, report.months().get(2).invoiceCount());
    }

    @Test void theLastDayIsIncludedAndTheDoctorFilterIsPassedOn() {
        service.revenue(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 2L);

        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), repo.from);
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), repo.to);
        assertEquals(2L, repo.doctorId);
    }

    @Test void invalidPeriodsAreRefused() {
        var day = LocalDate.of(2026, 12, 1);
        assertThrows(BusinessRuleException.class, () -> service.revenue(null, day, null));
        assertThrows(BusinessRuleException.class, () -> service.revenue(day, null, null));
        assertThrows(BusinessRuleException.class, () -> service.revenue(day, day.minusDays(1), null));
        assertThrows(BusinessRuleException.class, () -> service.revenue(day, day.plusYears(3), null));
        assertDoesNotThrow(() -> service.revenue(day, day.plusDays(1095), null));
        assertThrows(BusinessRuleException.class, () -> service.revenueByDoctor(null, day, null));
        assertThrows(BusinessRuleException.class, () -> service.activity(day, day.minusDays(1), null));
    }

    @Test void numberOfProceduresIsKeptBetweenOneAndFifty() {
        var day = LocalDate.of(2026, 12, 1);
        service.topProcedures(day, day, null, 10);
        assertEquals(10, repo.limit);
        service.topProcedures(day, day, null, 0);
        assertEquals(1, repo.limit);
        service.topProcedures(day, day, null, 5000);
        assertEquals(50, repo.limit);
    }

    @Test void activityComesFromTheCountsAndComputesTheCancellationRate() {
        repo.counts = new ActivityCounts(6, 2, 5, 3);
        var report = service.activity(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

        assertEquals(6, report.plannedAppointments());
        assertEquals(5, report.validatedConsultations());
        assertEquals(3, report.newPatients());
        assertEquals(0.25, report.cancellationRate(), 0.0001);
    }

    @Test void noAppointmentsMeansNoCancellationRate() {
        var report = service.activity(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 2L);

        assertEquals(0.0, report.cancellationRate(), 0.0001);
        assertNull(report.newPatients());
    }

    @Test void csvExportIsWrittenAndRefusesAMissingPath(@TempDir Path folder) throws Exception {
        repo.days = List.of(day("2026-12-02", 2, "700.00"));
        var file = folder.resolve("ca.csv");
        service.exportRevenueCsv(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), null, file);

        var lines = Files.readString(file).split("\r\n");
        assertEquals("\uFEFFDate;Factures;Montant (MAD)", lines[0]);
        assertEquals("02/12/2026;2;700,00", lines[1]);
        assertEquals("Total;2;700,00", lines[2]);
        assertThrows(BusinessRuleException.class, () ->
                service.exportRevenueCsv(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), null, null));
    }

    @Test void doctorsComeFromTheReferenceList() {
        assertEquals(List.of(new Choice(2L, "Dr Amine Dentiste")), service.doctors());
    }
}
