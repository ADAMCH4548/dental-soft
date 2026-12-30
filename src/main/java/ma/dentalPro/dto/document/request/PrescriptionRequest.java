package ma.dentalPro.dto.document.request;

import java.util.List;

/** The medication lines of a new prescription, in the order they are printed. */
public record PrescriptionRequest(List<PrescriptionItem> items) {}
