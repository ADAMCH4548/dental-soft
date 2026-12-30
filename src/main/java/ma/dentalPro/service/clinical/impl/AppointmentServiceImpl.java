package ma.dentalPro.service.clinical.impl;

import ma.dentalPro.domain.appointment.Appointment;
import ma.dentalPro.dto.appointment.request.AppointmentRequest;
import ma.dentalPro.dto.appointment.response.AppointmentDto;
import ma.dentalPro.dto.appointment.mapper.AppointmentDtoMapper;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.dto.reference.Choice;
import ma.dentalPro.repository.api.clinical.AppointmentRepo;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.service.clinical.api.AppointmentService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class AppointmentServiceImpl implements AppointmentService {
    private final AppointmentRepo appointments;
    private final ReferenceRepo references;
    private final JdbcTransactionManager tx;
    private final Clock clock;

    public AppointmentServiceImpl(AppointmentRepo appointments, ReferenceRepo references,
                                  JdbcTransactionManager tx) {
        this(appointments, references, tx, Clock.systemDefaultZone());
    }

    public AppointmentServiceImpl(AppointmentRepo appointments, ReferenceRepo references,
                                  JdbcTransactionManager tx, Clock clock) {
        this.appointments = appointments;
        this.references = references;
        this.tx = tx;
        this.clock = clock;
    }

    @Override public List<AppointmentDto> findByDay(LocalDate day, Long doctorId) {
        return AppointmentDtoMapper.toDtos(
                appointments.findBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay(), doctorId));
    }

    @Override public List<AppointmentDto> findByWeek(LocalDate monday, Long doctorId) {
        return AppointmentDtoMapper.toDtos(
                appointments.findBetween(monday.atStartOfDay(), monday.plusDays(7).atStartOfDay(), doctorId));
    }

    @Override public List<AppointmentDto> findByPatient(Long patientId) {
        return AppointmentDtoMapper.toDtos(appointments.findByPatient(patientId));
    }

    @Override public AppointmentDto create(AppointmentRequest request) {
        check(request);
        return tx.execute(() -> {
            var recordId = reserve(request, null);
            var id = appointments.insert(recordId, AppointmentDtoMapper.toSlot(request));
            return AppointmentDtoMapper.toDto(appointments.findById(id).orElseThrow());
        });
    }

    @Override public AppointmentDto update(Long id, AppointmentRequest request) {
        checkFields(request);
        return tx.execute(() -> {
            var current = requireEditable(id);
            // Same slot: only the reason or notes change, so a started appointment stays editable.
            var sameSlot = current.patientId().equals(request.patientId())
                    && current.doctorId().equals(request.doctorId())
                    && current.start().equals(request.start())
                    && current.end().equals(request.end());
            if (!sameSlot) checkNotPast(request);
            var recordId = sameSlot
                    ? references.medicalRecordId(request.patientId()).orElseThrow()
                    : reserve(request, id);
            appointments.update(id, recordId, AppointmentDtoMapper.toSlot(request));
            return AppointmentDtoMapper.toDto(appointments.findById(id).orElseThrow());
        });
    }

    @Override public void cancel(Long id) {
        tx.execute(() -> {
            requireEditable(id);
            appointments.cancel(id);
            return null;
        });
    }

    @Override public List<Choice> doctors() { return references.doctors(); }

    @Override public List<Choice> patients() { return references.patients(); }

    private void check(AppointmentRequest r) {
        checkFields(r);
        checkNotPast(r);
    }

    private void checkNotPast(AppointmentRequest r) {
        if (r.start().isBefore(LocalDateTime.now(clock)))
            throw new BusinessRuleException("Un rendez-vous ne peut pas être placé dans le passé.");
    }

    private void checkFields(AppointmentRequest r) {
        if (r.patientId() == null) throw new BusinessRuleException("Choisissez un patient.");
        if (r.doctorId() == null) throw new BusinessRuleException("Choisissez un médecin.");
        if (r.start() == null || r.end() == null || !r.end().isAfter(r.start()))
            throw new BusinessRuleException("La fin du rendez-vous doit être après son début.");
    }

    private Long reserve(AppointmentRequest r, Long excludedId) {
        var recordId = references.medicalRecordId(r.patientId())
                .orElseThrow(() -> new BusinessRuleException("Ce patient n'a pas de dossier médical."));
        appointments.lockDoctor(r.doctorId());
        if (appointments.overlaps(r.doctorId(), recordId, r.start(), r.end(), excludedId))
            throw new BusinessRuleException("Le médecin ou le patient a déjà un rendez-vous sur ce créneau.");
        return recordId;
    }

    private Appointment requireEditable(Long id) {
        appointments.lockAppointment(id);
        if (appointments.isWaiting(id))
            throw new BusinessRuleException("Retirez le patient de la salle d’attente avant de modifier ce rendez-vous.");
        var current = appointments.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Rendez-vous introuvable."));
        if (current.status() == AppointmentStatus.CANCELLED)
            throw new BusinessRuleException("Ce rendez-vous est annulé.");
        if (current.consultationId() != null)
            throw new BusinessRuleException("Une consultation existe déjà pour ce rendez-vous.");
        return current;
    }
}
