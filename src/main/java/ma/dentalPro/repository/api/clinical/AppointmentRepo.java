package ma.dentalPro.repository.api.clinical;

import ma.dentalPro.domain.appointment.Appointment;
import ma.dentalPro.domain.appointment.AppointmentSlot;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepo {
    /** Appointments starting in [from, to). doctorId may be null (all doctors). */
    List<Appointment> findBetween(LocalDateTime from, LocalDateTime to, Long doctorId);
    List<Appointment> findByPatient(Long patientId);
    Optional<Appointment> findById(Long id);
    void lockAppointment(Long id);
    boolean isWaiting(Long id);
    Long insert(Long medicalRecordId, AppointmentSlot slot);
    void update(Long id, Long medicalRecordId, AppointmentSlot slot);
    void cancel(Long id);
    /** Row lock on the doctor so two bookings cannot pass the overlap check together. */
    void lockDoctor(Long doctorId);
    /** True when the doctor or the patient already has a planned appointment in the slot. */
    boolean overlaps(Long doctorId, Long medicalRecordId, LocalDateTime start, LocalDateTime end, Long excludedId);
}
