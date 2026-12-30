package ma.dentalPro.ui.modules.analytics.view;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import javax.swing.*;
import ma.dentalPro.domain.analytics.DailyRevenue;
import ma.dentalPro.domain.analytics.DoctorRevenue;
import ma.dentalPro.domain.analytics.ProcedureRevenue;
import ma.dentalPro.dto.analytics.response.ActivityReport;
import ma.dentalPro.dto.analytics.response.MonthlyRevenue;
import ma.dentalPro.dto.analytics.response.RevenueReport;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.ui.modules.analytics.controller.AnalyticsController;
import ma.dentalPro.ui.modules.common.ListTable;
import ma.dentalPro.ui.modules.common.ListTable.Column;
import ma.dentalPro.ui.modules.common.Ui;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Clinic statistics over a chosen period: invoiced revenue (validated invoices) per day, month, doctor and
 * procedure, plus the activity of the clinic. A doctor only sees their own figures.
 */
public class AnalyticsView extends JPanel {
    /** Above this many days the chart shows months instead of days. */
    private static final int CHART_DAYS_LIMIT = 62;
    private static final Choice WHOLE_CLINIC = new Choice(null, "Tout le cabinet");
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.FRANCE);
    private static final DateTimeFormatter SHORT_MONTH = DateTimeFormatter.ofPattern("MMM uu", Locale.FRANCE);

    private enum Period {
        TODAY("Aujourd'hui", day -> day, day -> day),
        LAST_7_DAYS("7 derniers jours", day -> day.minusDays(6), day -> day),
        THIS_MONTH("Ce mois-ci", day -> day.withDayOfMonth(1), day -> day),
        LAST_MONTH("Mois dernier", day -> day.minusMonths(1).withDayOfMonth(1),
                day -> day.withDayOfMonth(1).minusDays(1)),
        THIS_YEAR("Cette année", day -> day.withDayOfYear(1), day -> day),
        CUSTOM("Dates libres", null, null);

        private final String label;
        private final UnaryOperator<LocalDate> from;
        private final UnaryOperator<LocalDate> to;

        Period(String label, UnaryOperator<LocalDate> from, UnaryOperator<LocalDate> to) {
            this.label = label;
            this.from = from;
            this.to = to;
        }

        @Override public String toString() { return label; }
    }

    private final AnalyticsController controller;
    private final UserPrincipal user;
    private final boolean ownFiguresOnly;

    private final JComboBox<Period> period = new JComboBox<>(Period.values());
    private final JTextField from = new JTextField(9);
    private final JTextField to = new JTextField(9);
    private final JComboBox<Choice> doctor = new JComboBox<>();

    private final JLabel total = new JLabel("—");
    private final JLabel invoices = new JLabel("—");
    private final JLabel average = new JLabel("—");
    private final JLabel bestDay = new JLabel("—");

    private final BarChart chart = new BarChart();
    private final ListTable<DailyRevenue> dayTable = new ListTable<>(
            new Column<>("Jour", d -> d.day().format(Ui.DATE)),
            new Column<>("Factures", DailyRevenue::invoiceCount),
            new Column<>("Montant", d -> Ui.money(d.amount())));
    private final ListTable<MonthlyRevenue> monthTable = new ListTable<>(
            new Column<>("Mois", m -> capitalize(m.month().format(MONTH))),
            new Column<>("Factures", MonthlyRevenue::invoiceCount),
            new Column<>("Montant", m -> Ui.money(m.amount())));
    private final ListTable<DoctorRevenue> doctorTable = new ListTable<>(
            new Column<>("Médecin", DoctorRevenue::doctorName),
            new Column<>("Factures", DoctorRevenue::invoiceCount),
            new Column<>("Montant", d -> Ui.money(d.amount())));
    private final ListTable<ProcedureRevenue> procedureTable = new ListTable<>(
            new Column<>("Acte", ProcedureRevenue::label),
            new Column<>("Quantité", ProcedureRevenue::quantity),
            new Column<>("Montant", p -> Ui.money(p.amount())));
    private final JLabel[] activity = {new JLabel(), new JLabel(), new JLabel(), new JLabel(), new JLabel()};

    public AnalyticsView(AnalyticsController controller, UserPrincipal user) {
        this.controller = controller;
        this.user = user;
        this.ownFiguresOnly = controller.isRestrictedToOwnFigures(user);

        applyPeriod(Period.THIS_MONTH);
        period.setSelectedItem(Period.THIS_MONTH);
        period.addActionListener(e -> {
            var chosen = (Period) period.getSelectedItem();
            if (chosen != Period.CUSTOM) {
                applyPeriod(chosen);
                Ui.run(this, this::refresh);
            }
        });

        var filters = Ui.row(new JLabel("Période"), period, new JLabel("du"), from, new JLabel("au"), to);
        if (!ownFiguresOnly) {
            doctor.addItem(WHOLE_CLINIC);
            controller.doctors(user).forEach(doctor::addItem);
            filters.add(new JLabel("Médecin"));
            filters.add(doctor);
        }
        filters.add(Ui.button("Actualiser", Theme.Symbol.REFRESH, false, this::refresh));

        var tabs = new JTabbedPane();
        var revenueTab = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        revenueTab.setOpaque(false);
        revenueTab.add(chart, BorderLayout.NORTH);
        revenueTab.add(dayTable, BorderLayout.CENTER);
        tabs.addTab("Chiffre d'affaires par jour", revenueTab);
        tabs.addTab("Par mois", monthTable);
        if (!ownFiguresOnly) tabs.addTab("Par médecin", doctorTable);
        tabs.addTab("Actes les plus facturés", procedureTable);
        tabs.addTab("Activité", activityPanel());

        var center = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        center.setOpaque(false);
        center.add(cards(), BorderLayout.NORTH);
        center.add(tabs, BorderLayout.CENTER);

        var actions = Ui.row(Ui.button("Exporter en CSV", Theme.Symbol.SAVE, true, this::exportCsv));
        var note = new JLabel("Chiffre d'affaires = factures validées, par jour de validation. "
                + "Les paiements ne sont pas encore suivis.");
        note.setFont(Theme.font(Font.PLAIN, 12));
        note.setForeground(Theme.TEXT_MUTED);
        actions.add(note);

        Ui.layout(this, "Statistiques", Theme.Symbol.FINANCE, filters, center, actions);
        refresh();
    }

    private void applyPeriod(Period chosen) {
        var today = LocalDate.now();
        from.setText(chosen.from.apply(today).format(Ui.DATE));
        to.setText(chosen.to.apply(today).format(Ui.DATE));
    }

    private Long selectedDoctor() {
        var chosen = (Choice) doctor.getSelectedItem();
        return chosen == null ? null : chosen.id();
    }

    private LocalDate start() { return Ui.date(from.getText()); }

    private LocalDate end() { return Ui.date(to.getText()); }

    private void refresh() {
        var start = start();
        var end = end();
        var doctorId = selectedDoctor();

        var revenue = controller.revenue(start, end, doctorId, user);
        total.setText(Ui.money(revenue.total()));
        invoices.setText(String.valueOf(revenue.invoiceCount()));
        average.setText(Ui.money(revenue.averageInvoice()));
        bestDay.setText(revenue.bestDay() == null ? "—"
                : revenue.bestDay().format(Ui.DATE) + " · " + Ui.money(revenue.bestDayAmount()));
        showChart(revenue);
        dayTable.setRows(revenue.days().stream().filter(d -> d.invoiceCount() > 0).toList());
        monthTable.setRows(revenue.months());

        if (!ownFiguresOnly) doctorTable.setRows(controller.revenueByDoctor(start, end, doctorId, user));
        procedureTable.setRows(controller.topProcedures(start, end, doctorId, user));
        showActivity(controller.activity(start, end, doctorId, user));
    }

    private void showChart(RevenueReport revenue) {
        if (revenue.days().size() <= CHART_DAYS_LIMIT) {
            chart.setData("Chiffre d'affaires par jour (MAD)",
                    revenue.days().stream().map(d -> d.day().format(SHORT_DAY)).toList(),
                    revenue.days().stream().map(DailyRevenue::amount).toList());
        } else {
            chart.setData("Chiffre d'affaires par mois (MAD)",
                    revenue.months().stream().map(m -> capitalize(m.month().format(SHORT_MONTH))).toList(),
                    revenue.months().stream().map(MonthlyRevenue::amount).toList());
        }
    }

    private void showActivity(ActivityReport report) {
        activity[0].setText(String.valueOf(report.plannedAppointments()));
        activity[1].setText(String.valueOf(report.cancelledAppointments()));
        activity[2].setText(String.format(Locale.FRANCE, "%.0f %%", report.cancellationRate() * 100));
        activity[3].setText(String.valueOf(report.validatedConsultations()));
        activity[4].setText(report.newPatients() == null ? "— (vue cabinet uniquement)"
                : String.valueOf(report.newPatients()));
    }

    private void exportCsv() {
        var start = start();
        var end = end();
        var doctorId = selectedDoctor();
        controller.revenue(start, end, doctorId, user); // same checks as the screen, before asking for a file
        var path = Ui.chooseCsv(this, "chiffre-affaires-" + start + "-" + end);
        if (path == null) return;
        controller.exportRevenueCsv(start, end, doctorId, path, user);
        JOptionPane.showMessageDialog(this, "Fichier enregistré : " + path.getFileName(),
                "Export", JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel cards() {
        var panel = new JPanel(new GridLayout(1, 4, Theme.SPACE_SM, 0));
        panel.setOpaque(false);
        panel.add(card("Chiffre d'affaires facturé", total));
        panel.add(card("Factures validées", invoices));
        panel.add(card("Facture moyenne", average));
        panel.add(card("Meilleur jour", bestDay));
        return panel;
    }

    private static JPanel card(String title, JLabel value) {
        var card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM)));
        var caption = new JLabel(title);
        caption.setFont(Theme.font(Font.PLAIN, 12));
        caption.setForeground(Theme.TEXT_MUTED);
        value.setFont(Theme.font(Font.BOLD, 17));
        value.setForeground(Theme.TEXT);
        card.add(caption, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel activityPanel() {
        var panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.SURFACE);
        var titles = new String[]{"Rendez-vous planifiés", "Rendez-vous annulés", "Taux d'annulation",
                "Consultations validées", "Nouveaux patients (dossiers créés)"};
        var c = new GridBagConstraints();
        c.insets = new Insets(8, 16, 8, 16);
        c.anchor = GridBagConstraints.WEST;
        for (var i = 0; i < titles.length; i++) {
            c.gridy = i;
            c.gridx = 0;
            panel.add(new JLabel(titles[i]), c);
            c.gridx = 1;
            activity[i].setFont(Theme.font(Font.BOLD, 14));
            panel.add(activity[i], c);
        }
        c.gridy = titles.length;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weighty = 1;
        c.anchor = GridBagConstraints.NORTHWEST;
        var hint = new JLabel("Un rendez-vous est « planifié » ou « annulé » : les absences ne sont pas suivies.");
        hint.setForeground(Theme.TEXT_MUTED);
        panel.add(hint, c);
        return panel;
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
