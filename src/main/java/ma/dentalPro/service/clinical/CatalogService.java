package ma.dentalPro.service.clinical;

import java.util.List;
import ma.dentalPro.domain.consultation.ProcedureItem;
import ma.dentalPro.dto.consultation.request.ProcedureRequest;
import ma.dentalPro.dto.consultation.response.ProcedureDto;
import ma.dentalPro.repository.api.clinical.ProcedureRepo;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

public class CatalogService {
    private final ProcedureRepo catalog;

    public CatalogService(ProcedureRepo catalog) { this.catalog = catalog; }

    public List<ProcedureDto> procedures() {
        return catalog.findAll().stream().map(p -> new ProcedureDto(
                p.id(), p.label(), p.description(), p.price(), p.active())).toList();
    }

    public void saveProcedure(ProcedureRequest item) {
        if (item == null || item.label() == null || item.label().isBlank())
            throw new BusinessRuleException("Le libellé est obligatoire.");
        var label = item.label().strip();
        var description = item.description() == null ? "" : item.description().strip();
        if (label.length() > 150 || description.length() > 500)
            throw new BusinessRuleException("Limites de saisie : 150 caractères pour le libellé et 500 pour la description.");
        var price = item.price();
        if (price == null || price.signum() < 0 || price.stripTrailingZeros().scale() > 2
                || price.precision() - price.scale() > 10)
            throw new BusinessRuleException("Saisissez un tarif entre 0 et 9 999 999 999,99 MAD.");
        if (item.id() != null && catalog.findById(item.id()).isEmpty())
            throw new BusinessRuleException("Acte introuvable.");
        if (catalog.labelExists(label, item.id()))
            throw new BusinessRuleException("Cet acte existe déjà.");
        catalog.save(new ProcedureItem(item.id(), label, description.isEmpty() ? null : description,
                price, item.active()));
    }
}
