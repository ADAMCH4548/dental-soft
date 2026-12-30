package ma.dentalPro.ui.modules.clinical.controller;

import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.appointment.response.WaitingEntry;
import ma.dentalPro.dto.consultation.response.ConsultationDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.clinical.impl.WaitingRoomService;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import static ma.dentalPro.ui.modules.clinical.controller.Privileges.*;

public class WaitingRoomController {
    private final WaitingRoomService service;

    public WaitingRoomController(WaitingRoomService service) { this.service = service; }

    private Long scope(UserPrincipal user, String privilege) {
        require(user, privilege);
        if (user.role() == RoleType.MEDECIN) return user.id();
        if (user.role() == RoleType.SECRETAIRE) return null;
        throw new BusinessRuleException("Accès à la salle d’attente refusé.");
    }

    private long doctor(UserPrincipal user) {
        var id = scope(user, CONSULTATION_MANAGE);
        if (id == null) throw new BusinessRuleException("Action réservée au médecin.");
        return id;
    }

    private void secretary(UserPrincipal user) {
        if (scope(user, APPOINTMENT_READ) != null)
            throw new BusinessRuleException("Action réservée au secrétariat.");
    }

    public List<WaitingEntry> queue(UserPrincipal user) { return service.queue(scope(user, APPOINTMENT_READ)); }
    public List<WaitingEntry> calls(UserPrincipal user) { secretary(user); return service.calls(); }
    public void acknowledge(long id, UserPrincipal user) { secretary(user); service.acknowledge(id); }
    public void arrive(long id, UserPrincipal user) { service.arrive(id, scope(user, APPOINTMENT_MANAGE)); }
    public void remove(long id, UserPrincipal user) { service.remove(id, scope(user, APPOINTMENT_MANAGE)); }
    public void call(long id, UserPrincipal user) { service.call(id, doctor(user)); }
    public ConsultationDto start(long id, UserPrincipal user) { return service.start(id, doctor(user)); }

    public void walkIn(Long patient, Long assigned, String reason, UserPrincipal user) {
        var doctor = scope(user, APPOINTMENT_MANAGE);
        if (patient == null || assigned == null) throw new BusinessRuleException("Choisissez un patient et un médecin.");
        service.walkIn(patient, doctor == null ? assigned : doctor, reason);
    }

    public ConsultationDto startFromRecord(long patient, String reason, UserPrincipal user) {
        return service.startFromRecord(patient, doctor(user), reason);
    }
}
