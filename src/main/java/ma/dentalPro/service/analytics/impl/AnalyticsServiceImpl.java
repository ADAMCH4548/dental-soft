package ma.dentalPro.service.analytics.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.dto.analytics.response.ActivityReport;
import ma.dentalPro.dto.analytics.response.MonthlyRevenue;
import ma.dentalPro.dto.analytics.response.RevenueReport;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.repository.api.analytics.AnalyticsRepo;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.service.analytics.api.AnalyticsService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

public class AnalyticsServiceImpl implements AnalyticsService {
    /** Three years: long enough for a yearly comparison, short enough for a quick screen. */
    static final int MAX_DAYS = 1096;
    static final int MAX_PROCEDURES = 50;

    private final AnalyticsRepo repo;
    private final ReferenceRepo references;

    public AnalyticsServiceImpl(AnalyticsRepo repo, ReferenceRepo references) {
        this.repo = repo;
        this.references = references;
    }

    @Override
    public RevenueReport revenue(LocalDate from, LocalDate to, Long doctorId) {
        checkPeriod(from, to);
        var rows = new HashMap<LocalDate, DailyRevenue>();
        for (var row : repo.revenueByDay(start(from), endExclusive(to), doctorId)) rows.put(row.day(), row);

        var days = new ArrayList<DailyRevenue>();
        var months = new LinkedHashMap<YearMonth, MonthlyRevenue>();
        var total = BigDecimal.ZERO;
        var count = 0;
        LocalDate bestDay = null;
        var bestAmount = BigDecimal.ZERO;
        for (var day = from; !day.isAfter(to); day = day.plusDays(1)) {
            var row = rows.getOrDefault(day, new DailyRevenue(day, 0, BigDecimal.ZERO));
            var amount = money(row.amount());
            days.add(new DailyRevenue(day, row.invoiceCount(), amount));
            total = total.add(amount);
            count += row.invoiceCount();
            if (row.invoiceCount() > 0 && amount.compareTo(bestAmount) > 0) {
                bestDay = day;
                bestAmount = amount;
            }
            months.merge(YearMonth.from(day), new MonthlyRevenue(YearMonth.from(day), row.invoiceCount(), amount),
                    (a, b) -> new MonthlyRevenue(a.month(), a.invoiceCount() + b.invoiceCount(),
                            a.amount().add(b.amount())));
        }
        var average = count == 0 ? money(BigDecimal.ZERO) : total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
        return new RevenueReport(from, to, money(total), count, average, bestDay, money(bestAmount),
                List.copyOf(days), List.copyOf(months.values()));
    }

    @Override
    public List<DoctorRevenue> revenueByDoctor(LocalDate from, LocalDate to, Long doctorId) {
        checkPeriod(from, to);
        return repo.revenueByDoctor(start(from), endExclusive(to), doctorId);
    }

    @Override
    public List<ProcedureRevenue> topProcedures(LocalDate from, LocalDate to, Long doctorId, int limit) {
        checkPeriod(from, to);
        return repo.revenueByProcedure(start(from), endExclusive(to), doctorId,
                Math.max(1, Math.min(limit, MAX_PROCEDURES)));
    }

    @Override
    public ActivityReport activity(LocalDate from, LocalDate to, Long doctorId) {
        checkPeriod(from, to);
        var counts = repo.activity(start(from), endExclusive(to), doctorId);
        return new ActivityReport(from, to, counts.plannedAppointments(), counts.cancelledAppointments(),
                counts.validatedConsultations(), counts.newPatients());
    }

    @Override
    public void exportRevenueCsv(LocalDate from, LocalDate to, Long doctorId, Path path) {
        if (path == null) throw new BusinessRuleException("Choisissez où enregistrer le fichier.");
        var csv = RevenueCsv.format(revenue(from, to, doctorId));
        try {
            Files.writeString(path, csv, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BusinessRuleException("Impossible d'écrire le fichier : " + e.getMessage());
        }
    }

    @Override
    public List<Choice> doctors() {
        return references.doctors();
    }

    private static void checkPeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new BusinessRuleException("Choisissez une période.");
        if (from.isAfter(to)) throw new BusinessRuleException("La date de début doit précéder la date de fin.");
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS)
            throw new BusinessRuleException("La période ne peut pas dépasser 3 ans.");
    }

    private static LocalDateTime start(LocalDate from) { return from.atStartOfDay(); }

    /** The repository periods end before this instant, so the last day is fully included. */
    private static LocalDateTime endExclusive(LocalDate to) { return to.plusDays(1).atStartOfDay(); }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
