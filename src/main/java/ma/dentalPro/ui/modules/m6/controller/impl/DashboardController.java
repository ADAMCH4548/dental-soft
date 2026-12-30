package ma.dentalPro.ui.modules.m6.controller.impl;
import ma.dentalPro.service.m6.impl.DashboardService;

import java.time.LocalDate;

public final class DashboardController {
    private final DashboardService service;
    public DashboardController(DashboardService service) { this.service = service; }
    public DashboardService.Result consulter(String debut, String fin) {
        return service.consulter(LocalDate.parse(debut.trim()), LocalDate.parse(fin.trim()));
    }
}
