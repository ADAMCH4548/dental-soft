package ma.dentalPro.service.clinical.impl;

import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.ConsultationAct;
import ma.dentalPro.domain.consultation.ProcedureItem;
import ma.dentalPro.dto.consultation.mapper.ConsultationDtoMapper;
import ma.dentalPro.dto.consultation.request.ConsultationActRequest;
import ma.dentalPro.dto.consultation.request.ConsultationNotesRequest;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.domain.enums.AppointmentStatus;
import ma.dentalPro.repository.api.clinical.AppointmentRepo;
import ma.dentalPro.repository.api.clinical.ConsultationRepo;
import ma.dentalPro.repository.api.clinical.ProcedureRepo;
import ma.dentalPro.repository.api.clinical.ReferenceRepo;
import ma.dentalPro.service.clinical.api.ConsultationService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ConsultationServiceImpl implements ConsultationService {
    private final ConsultationRepo consultations;
    private final AppointmentRepo appointments;
    private final ProcedureRepo catalog;
    private final ReferenceRepo references;
    private final JdbcTransactionManager tx;
    private final Clock clock;

    public ConsultationServiceImpl(ConsultationRepo consultations, AppointmentRepo appointments,
                                   ProcedureRepo catalog, ReferenceRepo references, JdbcTransactionManager tx) {
        this(consultations, appointments, catalog, references, tx, Clock.systemDefaultZone());
    }

    public ConsultationServiceImpl(ConsultationRepo consultations, AppointmentRepo appointments,
                                   ProcedureRepo catalog, ReferenceRepo references,
                                   JdbcTransactionManager tx, Clock clock) {
        this.consultations = consultations;
        this.appointments = appointments;
        this.catalog = catalog;
        this.references = references;
        this.tx = tx;
        this.clock = clock;
    }

    @Override public List<ConsultationDto> findAll() {
        return ConsultationDtoMapper.toDtos(consultations.findAll());
    }

    @Override public List<ConsultationDto> findByPatient(long patientId) {
        return ConsultationDtoMapper.toDtos(consultations.findByPatient(patientId));
    }

    @Override public ConsultationDto findById(Long id) {
        return consultations.findById(id).map(ConsultationDtoMapper::toDto)
                .orElseThrow(() -> new BusinessRuleException("Consultation introuvable."));
    }

    @Override public ConsultationDto startFromAppointment(Long appointmentId, Long doctorId) {
        return tx.execute(() -> {
            var appointment = appointments.findById(appointmentId)
                    .orElseThrow(() -> new BusinessRuleException("Rendez-vous introuvable."));
            if (appointment.status() == AppointmentStatus.CANCELLED)
                throw new BusinessRuleException("Ce rendez-vous est annulé.");
            if (!appointment.doctorId().equals(doctorId))
                throw new BusinessRuleException("Ce rendez-vous appartient à un autre médecin.");
            if (appointment.consultationId() != null) return findById(appointment.consultationId());
            if (appointment.start().toLocalDate().isAfter(LocalDate.now(clock)))
                throw new BusinessRuleException("Ce rendez-vous n'a pas encore eu lieu.");
            var recordId = recordOf(appointment.patientId());
            return findById(consultations.insert(recordId, appointmentId, doctorId, now(), appointment.reason()));
        });
    }

    @Override public ConsultationDto startWalkIn(Long patientId, Long doctorId, String reason) {
        if (patientId == null) throw new BusinessRuleException("Choisissez un patient.");
        return tx.execute(() -> findById(
                consultations.insert(recordOf(patientId), null, doctorId, now(), clean(reason))));
    }

    @Override public ConsultationDto saveNotes(Long id, Long doctorId, ConsultationNotesRequest request) {
        return tx.execute(() -> {
            requireOpen(id, doctorId);
            consultations.updateNotes(id, clean(request.reason()), clean(request.observations()),
                    clean(request.diagnosis()));
            return findById(id);
        });
    }

    @Override public ConsultationDto addAct(Long id, Long doctorId, ConsultationActRequest request) {
        var quantity = request.quantity();
        var price = request.price();
        if (quantity <= 0) throw new BusinessRuleException("La quantité doit être positive.");
        if (price != null && price.signum() < 0) throw new BusinessRuleException("Le prix ne peut pas être négatif.");
        return tx.execute(() -> {
            requireOpen(id, doctorId);
            var item = catalog.findById(request.procedureId()).filter(ProcedureItem::active)
                    .orElseThrow(() -> new BusinessRuleException("Choisissez un acte actif."));
            consultations.addAct(id, new ConsultationAct(null, item.id(), item.label(), quantity,
                    price == null ? item.price() : price, clean(request.tooth()), clean(request.remark())));
            return findById(id);
        });
    }

    @Override public ConsultationDto removeAct(Long id, Long doctorId, Long actId) {
        return tx.execute(() -> {
            requireOpen(id, doctorId);
            if (!consultations.removeAct(id, actId)) throw new BusinessRuleException("Acte introuvable.");
            return findById(id);
        });
    }

    @Override public ConsultationDto validate(Long id, Long doctorId) {
        return tx.execute(() -> {
            var current = requireOpen(id, doctorId);
            if (current.diagnosis() == null) throw new BusinessRuleException("Saisissez le diagnostic avant de valider.");
            if (current.acts().isEmpty()) throw new BusinessRuleException("Ajoutez au moins un acte avant de valider.");
            consultations.markValidated(id);
            return findById(id);
        });
    }

    @Override public List<String> antecedents(Long patientId) {
        return references.antecedents(patientId);
    }

    @Override public List<ProcedureDto> procedures() {
        return ConsultationDtoMapper.toProcedureDtos(catalog.findAll());
    }

    @Override public void saveProcedure(ProcedureRequest item) {
        var label = clean(item.label());
        if (label == null) throw new BusinessRuleException("Le libellé est obligatoire.");
        if (item.price() == null || item.price().signum() < 0)
            throw new BusinessRuleException("Le prix doit être un nombre positif.");
        if (catalog.labelExists(label, item.id())) throw new BusinessRuleException("Cet acte existe déjà.");
        catalog.save(new ProcedureItem(item.id(), label, clean(item.description()), item.price(), item.active()));
    }

    private Consultation requireOpen(Long id, Long doctorId) {
        var consultation = consultations.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessRuleException("Consultation introuvable."));
        if (!consultation.doctorId().equals(doctorId))
            throw new BusinessRuleException("Seul le médecin de la consultation peut la modifier.");
        if (!consultation.isOpen()) throw new BusinessRuleException("Une consultation validée n'est plus modifiable.");
        return consultation;
    }

    private Long recordOf(Long patientId) {
        return references.medicalRecordId(patientId)
                .orElseThrow(() -> new BusinessRuleException("Ce patient n'a pas de dossier médical."));
    }

    private LocalDateTime now() { return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS); }

    private static String clean(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
