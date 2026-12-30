package ma.dentalPro.dto.reference;

/** id + label pair used to fill drop-down lists. */
public record Choice(Long id, String label) {
    @Override public String toString() { return label; }
}
