package ma.dentalPro.dto.document.request;

/** One line of a prescription. Only the medication is mandatory. */
public record PrescriptionItem(String medication, String dosage, String duration, String instructions) {}
