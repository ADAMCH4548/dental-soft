package ma.dentalPro.ui.modules.common;

import ma.dentalPro.dto.reference.Choice;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** A search box over a filtered list: type part of a name or CIN, then pick. */
public class SearchPicker extends JPanel {
    private final List<Choice> all;
    private final JTextField search = new JTextField(24);
    private final DefaultListModel<Choice> model = new DefaultListModel<>();
    private final JList<Choice> list = new JList<>(model);

    public SearchPicker(List<Choice> all) {
        super(new BorderLayout(0, 4));
        this.all = all;
        search.setToolTipText("Nom ou CIN");
        list.setVisibleRowCount(5);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        var top = new JPanel(new BorderLayout(6, 0));
        top.add(new JLabel("Nom ou CIN :"), BorderLayout.WEST);
        top.add(search, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(list), BorderLayout.CENTER);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { apply(); }
            @Override public void removeUpdate(DocumentEvent e) { apply(); }
            @Override public void changedUpdate(DocumentEvent e) { apply(); }
        });
        apply();
    }

    /** Matches every typed word, ignoring case and accents. */
    public static List<Choice> filter(List<Choice> choices, String term) {
        var words = fold(term).trim().split("\\s+");
        return choices.stream().filter(c -> {
            var label = fold(c.label());
            for (var word : words) if (!label.contains(word)) return false;
            return true;
        }).toList();
    }

    private static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private void apply() {
        var previous = list.getSelectedValue();
        var typed = search.getText();
        model.clear();
        filter(all, typed).forEach(model::addElement);
        if (previous != null && model.contains(previous)) list.setSelectedValue(previous, true);
        else if (!typed.isBlank() && model.size() == 1) list.setSelectedIndex(0);
    }

    public Choice selected() { return list.getSelectedValue(); }

    public void select(Long id) {
        all.stream().filter(c -> c.id().equals(id)).findFirst().ifPresent(c -> list.setSelectedValue(c, true));
    }
}
