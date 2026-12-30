package ma.dentalPro.ui.modules.patient.controller.impl;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.response.*;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.view.PatientWorkspaceFrame;

@AllArgsConstructor
public class PatientControllerImpl implements PatientController {

    private final PatientService service;
    private final PatientRegistrationService registrationService;
    private final AntecedentService antecedentService;
    private final DossierMedicalService dossierMedicalService;
    private final AuthService authService;

    /** The patient module is closed to accounts without the matching privilege. */
    private void require(String privilege) {
        var user = authService.getCurrentPrincipal();
        if (user == null || !user.privileges().contains(privilege)) {
            throw new BusinessRuleException("Vous n'avez pas le droit d'effectuer cette action.");
        }
    }

    @Override
    public void getAllPatients() {
        require("PATIENT_READ");
        System.out.println("Call for Patient Controller to show result in console");
        var result = service.getPatientsSortedByName();
        result.forEach(patient ->
                System.out.println("- Patient : " + patient.nomComplet()
                        + " agé de " + patient.age() + " ans"
                        + " | dossier : " + patient.numeroDossier()));
    }

    @Override
    public void showPatients(UserPrincipal principal) {
        if (principal == null) throw new IllegalArgumentException("La session utilisateur est obligatoire");
        javax.swing.SwingUtilities.invokeLater(() ->
                new PatientWorkspaceFrame(this, principal).setVisible(true));
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche) {
        require("PATIENT_READ");
        return service.findPage(page, 10, recherche);
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche,
                                   ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                   ma.dentalPro.dto.patient.request.SortDirection direction,
                                   ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
        require("PATIENT_READ");
        return service.findPage(page, 10, recherche, sortField, direction, groupField);
    }

    @Override
    public PatientDetailsDto findById(Long idPatient) {
        require("PATIENT_READ");
        return service.findById(idPatient);
    }

    @Override
    public PatientDetailsDto save(PatientCreateRequest request) {
        require("PATIENT_CREATE");
        return registrationService.register(request);
    }

    @Override
    public PatientDetailsDto update(PatientUpdateRequest request) {
        require("PATIENT_UPDATE");
        return service.update(request);
    }

    @Override
    public boolean delete(Long idPatient) {
        require("PATIENT_DELETE");
        return service.deleteById(idPatient);
    }

    @Override
    public List<PatientSummaryDto> findByNomLike(String nom) {
        require("PATIENT_READ");
        return service.findByNomLike(nom);
    }

    @Override
    public List<AntecedentDto> getAntecedentsDisponibles() {
        require("PATIENT_READ");
        return antecedentService.findAvailable();
    }

    @Override public List<AntecedentDto> getAllAntecedents() {
        require("MEDICAL_ANTECEDENT_MANAGE");
        return antecedentService.findAll();
    }

    @Override public AntecedentDto saveAntecedent(AntecedentDto antecedent) {
        require("MEDICAL_ANTECEDENT_MANAGE");
        return antecedentService.save(antecedent);
    }

    @Override public boolean updateAntecedent(AntecedentDto antecedent) {
        require("MEDICAL_ANTECEDENT_MANAGE");
        return antecedentService.update(antecedent);
    }

    @Override public boolean deleteAntecedent(Long idAntecedent) {
        require("MEDICAL_ANTECEDENT_MANAGE");
        return antecedentService.deleteById(idAntecedent);
    }

    @Override
    public DossierMedicalDto getDossierMedical(Long idPatient) {
        require("MEDICAL_RECORD_READ");
        return dossierMedicalService.findByPatientId(idPatient);
    }

    @Override public boolean updateDossierMedical(DossierMedicalUpdateRequest request) {
        require("MEDICAL_RECORD_CREATE");
        return dossierMedicalService.update(request);
    }
}
