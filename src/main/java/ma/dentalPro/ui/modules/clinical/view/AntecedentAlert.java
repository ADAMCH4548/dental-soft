package ma.dentalPro.ui.modules.clinical.view;

import ma.dentalPro.ui.view.palette.Theme;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/** Warning box listing allergies and other antecedents. */
public final class AntecedentAlert {
    private AntecedentAlert() {}

    public static JComponent of(List<String> antecedents) {
        var text = new JTextArea(antecedents.isEmpty()
                ? "Aucun antécédent enregistré."
                : "⚠ Antécédents et allergies :\n• " + String.join("\n• ", antecedents));
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setColumns(22);
        text.setFont(Theme.font(Font.BOLD, 13));
        if (antecedents.isEmpty()) return text;
        text.setForeground(Theme.ERROR);
        text.setRows(Math.min(antecedents.size() + 1, 5));
        var scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.ERROR, 2));
        return scroll;
    }
}
