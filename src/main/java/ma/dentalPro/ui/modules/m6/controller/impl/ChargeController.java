package ma.dentalPro.ui.modules.m6.controller.impl;
import ma.dentalPro.service.m6.impl.ChargeService;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ChargeController {
    private final ChargeService service;
    public ChargeController(ChargeService service) { this.service = service; }
    public void enregistrer(String titre, String date, String montant, String description) {
        service.enregistrer(titre, LocalDate.parse(date.trim()), new BigDecimal(montant.trim().replace(',', '.')), description);
    }
}
