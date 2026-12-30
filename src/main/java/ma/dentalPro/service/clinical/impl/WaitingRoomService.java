package ma.dentalPro.service.clinical.impl;

import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.dto.appointment.response.WaitingEntry;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.repository.api.clinical.AppointmentRepo;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.repository.mySql.clinical.WaitingRoomRepo;
import ma.dentalPro.service.clinical.api.ConsultationService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

public record WaitingRoomService(WaitingRoomRepo room, AppointmentRepo appointments, ReferenceRepo references,
                                 ConsultationService consultations, JdbcTransactionManager tx) {
    public List<WaitingEntry> queue(Long doctor) { return room.queue(doctor); }
    public List<WaitingEntry> calls() { return room.calls(); }

    public void arrive(long appointmentId, Long doctor) {
        tx.execute(() -> {
            appointments.lockAppointment(appointmentId);
            var a = appointments.findById(appointmentId)
                    .orElseThrow(() -> new BusinessRuleException("Rendez-vous introuvable."));
            checkDoctor(doctor, a.doctorId());
            if (a.status() != AppointmentStatus.PLANNED || a.consultationId() != null
                    || !a.start().toLocalDate().equals(LocalDate.now()))
                throw new BusinessRuleException("Sélectionnez un rendez-vous du jour, non annulé et non consulté.");
            add(a.patientId(), a.doctorId(), appointmentId, a.reason());
            return null;
        });
    }

    public void walkIn(long patient, long doctor, String reason) {
        tx.execute(() -> {
            if (references.doctors().stream().noneMatch(d -> d.id() == doctor))
                throw new BusinessRuleException("Choisissez un médecin actif.");
            add(patient, doctor, null, reason);
            return null;
        });
    }

    private long recordId(long patient) {
        return room.lockRecord(patient).orElseThrow(() -> new BusinessRuleException("Dossier médical introuvable."));
    }

    private void add(long patient, long doctor, Long appointment, String reason) {
        long record = recordId(patient);
        if (room.activeId(record).isPresent())
            throw new BusinessRuleException("Ce patient est déjà en salle d’attente.");
        if (reason != null && reason.length() > 255)
            throw new BusinessRuleException("Le motif est limité à 255 caractères.");
        room.add(record, doctor, appointment, reason);
    }

    private static void checkDoctor(Long doctor, long assigned) {
        if (doctor != null && doctor != assigned)
            throw new BusinessRuleException("Ce patient attend un autre médecin.");
    }

    private WaitingEntry require(long id, Long doctor) {
        var entry = room.lock(id).orElseThrow(() -> new BusinessRuleException("Ce patient a déjà quitté la file."));
        checkDoctor(doctor, entry.doctorId());
        return entry;
    }

    public void call(long id, long doctor) {
        tx.execute(() -> {
            if (require(id, doctor).calledAt() == null) room.call(id);
            return null;
        });
    }

    public void acknowledge(long id) {
        tx.execute(() -> { room.acknowledge(id); return null; });
    }

    public void remove(long id, Long doctor) {
        tx.execute(() -> {
            require(id, doctor);
            room.leave(id, false);
            return null;
        });
    }

    public ConsultationDto start(long id, long doctor) {
        return tx.execute(() -> {
            var entry = require(id, doctor);
            var result = entry.appointmentId() == null
                    ? consultations.startWalkIn(entry.patientId(), doctor, entry.reason())
                    : consultations.startFromAppointment(entry.appointmentId(), doctor);
            room.leave(id, entry.calledAt() != null && !entry.acknowledged());
            return result;
        });
    }

    public ConsultationDto startFromRecord(long patient, long doctor, String reason) {
        return tx.execute(() -> {
            var waiting = room.activeId(recordId(patient));
            if (waiting.isPresent()) return start(waiting.get(), doctor);
            return consultations.startWalkIn(patient, doctor, reason);
        });
    }
}
