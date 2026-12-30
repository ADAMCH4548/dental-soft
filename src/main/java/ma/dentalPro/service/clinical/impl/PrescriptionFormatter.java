package ma.dentalPro.service.clinical.impl;

import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.dto.document.request.PrescriptionItem;
import ma.dentalPro.service.shared.exception.BusinessRuleException;

/**
 * Validates the lines of a prescription and turns them into the text stored in the document.
 * Stateless. The stored text stays readable as is, so older free-text prescriptions and new
 * structured ones are displayed and printed the same way.
 */
public final class PrescriptionFormatter {

    public static final int MAX_ITEMS = 15;
    public static final int MAX_CONTENT = 4000;
    static final int MAX_MEDICATION = 120;
    static final int MAX_DOSAGE = 120;
    static final int MAX_DURATION = 60;
    static final int MAX_INSTRUCTIONS = 200;

    private PrescriptionFormatter() {}

    /** Checks every line and returns the numbered text. */
    public static String format(List<PrescriptionItem> items) {
        if (items == null || items.isEmpty()) throw new BusinessRuleException("L'ordonnance est vide.");
        if (items.size() > MAX_ITEMS)
            throw new BusinessRuleException("Une ordonnance ne peut pas dépasser " + MAX_ITEMS + " médicaments.");
        var lines = new ArrayList<String>();
        for (var i = 0; i < items.size(); i++) {
            var item = items.get(i);
            if (item == null) throw new BusinessRuleException("Ligne " + (i + 1) + " : médicament manquant.");
            lines.add((i + 1) + ". " + line(i + 1, item));
        }
        var text = String.join("\n", lines);
        if (text.length() > MAX_CONTENT) throw new BusinessRuleException("L'ordonnance est trop longue.");
        return text;
    }

    /** One line of text for a single item, without its number (also used by the editing screen). */
    public static String summary(PrescriptionItem item) {
        return line(0, item);
    }

    private static String line(int number, PrescriptionItem item) {
        var where = number == 0 ? "" : "Ligne " + number + " : ";
        var medication = clean(item.medication());
        if (medication.isEmpty()) throw new BusinessRuleException(capitalize(where + "le médicament est obligatoire."));
        var dosage = limited(item.dosage(), MAX_DOSAGE, where + "la posologie");
        var duration = limited(item.duration(), MAX_DURATION, where + "la durée");
        var instructions = limited(item.instructions(), MAX_INSTRUCTIONS, where + "la remarque");
        limited(medication, MAX_MEDICATION, where + "le nom du médicament");

        var text = new StringBuilder(medication);
        if (!dosage.isEmpty()) text.append(" — ").append(dosage);
        if (!duration.isEmpty()) text.append(" — ").append(duration);
        if (!instructions.isEmpty()) text.append("\n   ").append(instructions);
        return text.toString();
    }

    private static String limited(String value, int max, String what) {
        var cleaned = clean(value);
        if (cleaned.length() > max)
            throw new BusinessRuleException(capitalize(what) + " dépasse " + max + " caractères.");
        return cleaned;
    }

    /** Line breaks and repeated spaces would break the layout of the printed line. */
    private static String clean(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ");
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
