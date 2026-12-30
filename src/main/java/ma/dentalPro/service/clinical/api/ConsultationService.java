package ma.dentalPro.service.clinical.api;

import ma.dentalPro.dto.consultation.request.ConsultationActRequest;
import ma.dentalPro.dto.consultation.request.ConsultationNotesRequest;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import java.util.List;

/** Every write takes the connected doctor: only the owner can change a consultation. */
public interface ConsultationService {
    List<ConsultationDto> findAll();
    List<ConsultationDto> findByPatient(long patientId);
    ConsultationDto findById(Long id);
    ConsultationDto startFromAppointment(Long appointmentId, Long doctorId);
    ConsultationDto startWalkIn(Long patientId, Long doctorId, String reason);
    ConsultationDto saveNotes(Long id, Long doctorId, ConsultationNotesRequest request);
    ConsultationDto addAct(Long id, Long doctorId, ConsultationActRequest request);
    ConsultationDto removeAct(Long id, Long doctorId, Long actId);
    ConsultationDto validate(Long id, Long doctorId);

    /** The patient's recorded antecedents, most critical first. */
    List<String> antecedents(Long patientId);
    List<ProcedureDto> procedures();
    void saveProcedure(ProcedureRequest request);
}
