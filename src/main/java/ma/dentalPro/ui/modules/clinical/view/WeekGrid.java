package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.dto.appointment.response.AppointmentDto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/** One week as half-hour slots by day. Cancelled appointments leave their slot free. */
public final class WeekGrid {
    private static final int SLOT = 30;

    private final LocalDate monday;
    private final List<AppointmentDto> items;
    private final int first;
    private final int last;

    public WeekGrid(LocalDate monday, List<AppointmentDto> appointments) {
        this.monday = monday;
        this.items = appointments.stream().filter(a -> a.status() != AppointmentStatus.CANCELLED).toList();
        // 08:00-19:00, widened when an appointment falls outside opening hours.
        int from = 8 * 60, to = 19 * 60;
        for (var a : items) {
            from = Math.min(from, minutes(a.start().toLocalTime()) / SLOT * SLOT);
            var end = a.end().toLocalDate().equals(a.start().toLocalDate())
                    ? minutes(a.end().toLocalTime()) : 24 * 60;
            to = Math.max(to, (end + SLOT - 1) / SLOT * SLOT);
        }
        first = from;
        last = to;
    }

    public int rows() { return (last - first) / SLOT; }

    public LocalTime time(int row) { return LocalTime.ofSecondOfDay((first + (long) row * SLOT) * 60); }

    /** Text of one cell; day 0 is Monday. */
    public String cell(int row, int day) {
        var start = monday.plusDays(day).atTime(time(row));
        var end = start.plusMinutes(SLOT);
        return items.stream().filter(a -> a.start().isBefore(end) && a.end().isAfter(start))
                .map(AppointmentDto::patientName).collect(Collectors.joining(", "));
    }

    private static int minutes(LocalTime t) { return t.getHour() * 60 + t.getMinute(); }
}
