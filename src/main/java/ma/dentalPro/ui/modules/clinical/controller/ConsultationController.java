package ma.dentalPro.ui.modules.clinical.controller;

import ma.dentalPro.dto.consultation.request.ConsultationActRequest;
import ma.dentalPro.dto.consultation.request.ConsultationNotesRequest;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.clinical.api.ConsultationService;
import java.util.List;
import static ma.dentalPro.ui.modules.clinical.controller.Privileges.*;

/** Privilege checks in front of the consultation and catalogue use cases. */
public class ConsultationController {
    private final ConsultationService service;

    public ConsultationController(ConsultationService service) { this.service = service; }

    public List<ConsultationDto> findAll(UserPrincipal u) {
        require(u, CONSULTATION_READ);
        return service.findAll().stream().map(c -> visibleTo(c, u)).toList();
    }

    public List<ConsultationDto> findByPatient(long patientId, UserPrincipal user) {
        require(user, CONSULTATION_READ);
        return service.findByPatient(patientId).stream().map(c -> visibleTo(c, user)).toList();
    }

    public ConsultationDto findById(Long id, UserPrincipal u) {
        require(u, CONSULTATION_READ);
        return visibleTo(service.findById(id), u);
    }

    /** Observations and diagnosis are for doctors only; the rest stays visible for invoicing. */
    private static ConsultationDto visibleTo(ConsultationDto c, UserPrincipal u) {
        return Privileges.has(u, CONSULTATION_MANAGE) ? c : c.withoutClinicalNotes();
    }

    public List<String> antecedents(Long patientId, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.antecedents(patientId);
    }

    public ConsultationDto startFromAppointment(Long appointmentId, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.startFromAppointment(appointmentId, u.id());
    }

    public ConsultationDto startWalkIn(Long patientId, String reason, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.startWalkIn(patientId, u.id(), reason);
    }

    public ConsultationDto saveNotes(Long id, ConsultationNotesRequest request, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.saveNotes(id, u.id(), request);
    }

    public ConsultationDto addAct(Long id, ConsultationActRequest request, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.addAct(id, u.id(), request);
    }

    public ConsultationDto removeAct(Long id, Long actId, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.removeAct(id, u.id(), actId);
    }

    public ConsultationDto validate(Long id, UserPrincipal u) {
        require(u, CONSULTATION_MANAGE);
        return service.validate(id, u.id());
    }

    public List<ProcedureDto> procedures(UserPrincipal u) { require(u, CONSULTATION_READ); return service.procedures(); }

    public void saveProcedure(ProcedureRequest item, UserPrincipal u) {
        require(u, CATALOG_MANAGE);
        service.saveProcedure(item);
    }
}
