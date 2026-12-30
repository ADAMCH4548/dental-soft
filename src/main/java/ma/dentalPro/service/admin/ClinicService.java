package ma.dentalPro.service.admin;

import ma.dentalPro.dto.clinic.ClinicInfo;
import ma.dentalPro.repository.mySql.clinical.ClinicRepoImpl;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.shared.RepositoryException;

/** Saved values win; until the first save the application.properties values are used. */
public class ClinicService {
    private final ClinicRepoImpl repo;
    private final ClinicInfo defaults;

    public ClinicService(ClinicRepoImpl repo, ClinicInfo defaults) {
        this.repo = repo;
        this.defaults = defaults;
    }

    /** The saved header, or the defaults; a database problem never blocks printing a document. */
    public ClinicInfo get() {
        try {
            return repo.find().orElse(defaults);
        } catch (RepositoryException e) {
            System.err.println("En-tête du cabinet illisible, valeurs par défaut utilisées : " + e.getMessage());
            return defaults;
        }
    }

    public void save(ClinicInfo info) {
        var name = clean(info.name());
        if (name.isEmpty()) throw new BusinessRuleException("Le nom du cabinet est obligatoire.");
        var address = clean(info.address());
        var phone = clean(info.phone());
        if (name.length() > 100 || address.length() > 200 || phone.length() > 30)
            throw new BusinessRuleException("Nom (100), adresse (200) ou téléphone (30) trop long.");
        repo.save(new ClinicInfo(name, address, phone));
    }

    private static String clean(String s) { return s == null ? "" : s.strip(); }
}
