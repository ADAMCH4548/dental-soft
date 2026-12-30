package ma.dentalPro.domain.m6;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Charge(String titre, LocalDate date, BigDecimal montant, String description, long auteurId) {}
