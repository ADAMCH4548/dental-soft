package ma.dentalPro.dto.appointment.mapper;

import ma.dentalPro.domain.appointment.Appointment;
import ma.dentalPro.domain.appointment.AppointmentSlot;
import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import java.util.List;

/** Converts appointment objects to DTOs. Static and stateless. */
public final class AppointmentDtoMapper {

    private AppointmentDtoMapper() {}

    public static AppointmentDto toDto(Appointment x) {
        return new AppointmentDto(x.id(), x.patientId(), x.patientName(), x.doctorId(), x.doctorName(), x.start(), x.end(), x.reason(), x.status(), x.notes(), x.consultationId());
    }

    public static List<AppointmentDto> toDtos(List<Appointment> items) {
        return items.stream().map(AppointmentDtoMapper::toDto).toList();
    }

    public static AppointmentSlot toSlot(AppointmentRequest r) {
        return new AppointmentSlot(r.doctorId(), r.start(), r.end(), r.reason(), r.notes());
    }
}
