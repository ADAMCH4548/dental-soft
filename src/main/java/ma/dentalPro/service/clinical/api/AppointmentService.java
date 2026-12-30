package ma.dentalPro.service.clinical.api;

import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.dto.reference.Choice;
import java.time.LocalDate;
import java.util.List;

public interface AppointmentService {
    List<AppointmentDto> findByDay(LocalDate day, Long doctorId);
    List<AppointmentDto> findByWeek(LocalDate monday, Long doctorId);
    List<AppointmentDto> findByPatient(Long patientId);
    AppointmentDto create(AppointmentRequest request);
    AppointmentDto update(Long id, AppointmentRequest request);
    void cancel(Long id);
    List<Choice> doctors();
    List<Choice> patients();
}
