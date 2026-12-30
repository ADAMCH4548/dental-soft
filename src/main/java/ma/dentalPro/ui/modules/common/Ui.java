package ma.dentalPro.ui.modules.common;

import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import javax.swing.*;
import ma.dentalPro.service.shared.exception.BusinessRuleException;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Small helpers shared by the module screens. */
public final class Ui {
    public static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private Ui() {}

    /** Runs a user action and shows any failure instead of losing it on the event thread. */
    public static boolean run(Component parent, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException e) {
            e.printStackTrace();
            Alert.error(parent, e.getMessage() == null ? "Une erreur inattendue est survenue." : e.getMessage());
            return false;
        }
    }

    public static LocalDate date(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException("Date invalide. Format attendu : jj/mm/aaaa.");
        }
    }

    public static LocalTime time(String text) {
        try {
            return LocalTime.parse(text.trim(), TIME);
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException("Heure invalide. Format attendu : hh:mm.");
        }
    }

    /** Accepts a comma or a dot; blank gives null. */
    public static BigDecimal amount(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return new BigDecimal(text.trim().replace(',', '.')).setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("Montant invalide.");
        }
    }

    public static String money(BigDecimal value) {
        return String.format(java.util.Locale.FRANCE, "%,.2f MAD", value);
    }

    public static JButton button(String text, Theme.Symbol symbol, boolean primary, Runnable action) {
        var button = Theme.actionButton(text, symbol, primary);
        button.addActionListener(e -> run(button, action));
        return button;
    }

    public static JPanel row(Component... components) {
        var panel = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, Theme.SPACE_XS));
        panel.setOpaque(false);
        for (var c : components) panel.add(c);
        return panel;
    }

    /** Title and filters on top, content in the middle, actions at the bottom. */
    public static void layout(JPanel page, String title, Theme.Symbol symbol,
                              JComponent filters, JComponent center, JComponent actions) {
        page.setLayout(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));
        var header = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        header.setOpaque(false);
        var label = new JLabel(title, Theme.symbol(symbol, 29, Theme.ACCENT), JLabel.LEFT);
        label.setFont(Theme.titleFont());
        label.setForeground(Theme.TEXT);
        header.add(label, BorderLayout.NORTH);
        header.add(filters, BorderLayout.CENTER);
        page.add(header, BorderLayout.NORTH);
        page.add(center, BorderLayout.CENTER);
        page.add(actions, BorderLayout.SOUTH);
    }

    /** Asks where to save a PDF; null when the user cancels. */
    public static java.nio.file.Path choosePdf(Component parent, String suggestedName) {
        var chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Document PDF", "pdf"));
        chooser.setSelectedFile(new java.io.File(suggestedName + ".pdf"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return null;
        var file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".pdf")) file = new java.io.File(file.getPath() + ".pdf");
        if (file.exists() && !Alert.confirm(parent, "Remplacer le fichier " + file.getName() + " ?")) return null;
        return file.toPath();
    }

    /** Asks where to save a CSV file; null when the user cancels. */
    public static java.nio.file.Path chooseCsv(Component parent, String suggestedName) {
        var chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Fichier CSV (Excel)", "csv"));
        chooser.setSelectedFile(new java.io.File(suggestedName + ".csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return null;
        var file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new java.io.File(file.getPath() + ".csv");
        if (file.exists() && !Alert.confirm(parent, "Remplacer le fichier " + file.getName() + " ?")) return null;
        return file.toPath();
    }

    /** Modal form. It stays open when saving fails so nothing typed is lost. */
    public static void form(Component parent, String title, Runnable onSave, Object... labelsAndFields) {
        var dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), title,
                Dialog.ModalityType.APPLICATION_MODAL);
        var fields = new JPanel(new GridBagLayout());
        var c = new GridBagConstraints();
        c.insets = new Insets(6, 8, 6, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        for (var i = 0; i < labelsAndFields.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.weightx = 0;
            fields.add(new JLabel((String) labelsAndFields[i]), c);
            c.gridx = 1;
            c.weightx = 1;
            fields.add((Component) labelsAndFields[i + 1], c);
        }
        fields.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        var save = button("Enregistrer", Theme.Symbol.SAVE, true, () -> {
            onSave.run();
            dialog.dispose();
        });
        var cancel = button("Annuler", Theme.Symbol.CANCEL_ACTION, false, dialog::dispose);
        dialog.add(fields, BorderLayout.CENTER);
        dialog.add(row(save, cancel), BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(520, dialog.getHeight()));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
