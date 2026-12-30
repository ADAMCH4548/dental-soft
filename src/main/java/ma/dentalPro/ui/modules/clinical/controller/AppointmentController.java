package ma.dentalPro.ui.modules.clinical.controller;

import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.clinical.api.AppointmentService;
import java.time.LocalDate;
import java.util.List;
import static ma.dentalPro.ui.modules.clinical.controller.Privileges.*;

/** Privilege checks in front of the appointment use cases. */
public class AppointmentController {
    private final AppointmentService service;

    public AppointmentController(AppointmentService service) { this.service = service; }

    public List<AppointmentDto> findByDay(LocalDate day, Long doctorId, UserPrincipal user) {
        require(user, APPOINTMENT_READ);
        return service.findByDay(day, doctorId);
    }

    public List<AppointmentDto> findByWeek(LocalDate monday, Long doctorId, UserPrincipal user) {
        require(user, APPOINTMENT_READ);
        return service.findByWeek(monday, doctorId);
    }

    public List<AppointmentDto> findByPatient(Long patientId, UserPrincipal user) {
        require(user, APPOINTMENT_READ);
        return service.findByPatient(patientId);
    }

    public void save(Long id, AppointmentRequest request, UserPrincipal user) {
        require(user, APPOINTMENT_MANAGE);
        if (id == null) service.create(request); else service.update(id, request);
    }

    public void cancel(Long id, UserPrincipal user) {
        require(user, APPOINTMENT_MANAGE);
        service.cancel(id);
    }

    public List<Choice> doctors(UserPrincipal user) { require(user, APPOINTMENT_READ); return service.doctors(); }

    public List<Choice> patients(UserPrincipal user) { require(user, APPOINTMENT_READ); return service.patients(); }
}
