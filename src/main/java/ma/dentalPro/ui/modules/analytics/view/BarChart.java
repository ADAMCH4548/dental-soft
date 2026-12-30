package ma.dentalPro.ui.modules.analytics.view;

import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import javax.swing.JComponent;
import ma.dentalPro.ui.view.palette.Theme;

/** A plain bar chart drawn with Java2D: one bar per label, a few grid lines, no outside library. */
final class BarChart extends JComponent {
    private static final int LABEL_SLOT = 56;

    private String title = "";
    private List<String> labels = List.of();
    private List<BigDecimal> values = List.of();

    BarChart() {
        setPreferredSize(new Dimension(640, 250));
    }

    void setData(String title, List<String> labels, List<BigDecimal> values) {
        this.title = title;
        this.labels = labels;
        this.values = values;
        repaint();
    }

    /** The smallest 1, 2, 5 or 10 times a power of ten that is not below the value. */
    static double niceMax(double max) {
        var power = Math.pow(10, Math.floor(Math.log10(max)));
        var factor = max / power;
        var nice = factor <= 1 ? 1 : factor <= 2 ? 2 : factor <= 5 ? 5 : 10;
        return nice * power;
    }

    /** Every how many bars a label is written, so that labels never overlap. */
    static int labelStep(int bars, double plotWidth) {
        var fit = Math.max(1, (int) (plotWidth / LABEL_SLOT));
        return Math.max(1, (int) Math.ceil((double) bars / fit));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        var g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            var width = getWidth();
            var height = getHeight();
            g.setColor(Theme.SURFACE);
            g.fillRoundRect(0, 0, width, height, 14, 14);
            g.setColor(Theme.BORDER);
            g.drawRoundRect(0, 0, width - 1, height - 1, 14, 14);

            g.setFont(Theme.font(Font.BOLD, 14));
            g.setColor(Theme.TEXT);
            g.drawString(title, 16, 24);

            var max = values.stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0);
            g.setFont(Theme.font(Font.PLAIN, 11));
            var metrics = g.getFontMetrics();
            if (max <= 0) {
                var message = "Aucune facture validée sur cette période.";
                g.setColor(Theme.TEXT_MUTED);
                g.drawString(message, (width - metrics.stringWidth(message)) / 2, height / 2 + 20);
                return;
            }

            var top = 40;
            var bottom = 28;
            var scale = niceMax(max);
            var left = metrics.stringWidth(axisLabel(scale)) + 24;
            var plotWidth = width - left - 16;
            var plotHeight = height - top - bottom;

            for (var i = 0; i <= 4; i++) {
                var y = top + plotHeight - plotHeight * i / 4;
                g.setColor(Theme.BORDER);
                g.drawLine(left, y, left + plotWidth, y);
                var text = axisLabel(scale * i / 4);
                g.setColor(Theme.TEXT_MUTED);
                g.drawString(text, left - 8 - metrics.stringWidth(text), y + metrics.getAscent() / 2 - 1);
            }

            var bars = values.size();
            var slot = (double) plotWidth / bars;
            var barWidth = Math.max(2, slot * 0.7);
            var step = labelStep(bars, plotWidth);
            for (var i = 0; i < bars; i++) {
                var barHeight = (int) Math.round(plotHeight * values.get(i).doubleValue() / scale);
                var x = left + slot * i + (slot - barWidth) / 2;
                g.setColor(Theme.ACCENT);
                g.fillRect((int) Math.round(x), top + plotHeight - barHeight, (int) Math.round(barWidth), barHeight);
                if (i % step == 0) {
                    var label = labels.get(i);
                    g.setColor(Theme.TEXT_MUTED);
                    g.drawString(label, (int) Math.round(left + slot * i + slot / 2 - metrics.stringWidth(label) / 2.0),
                            top + plotHeight + 18);
                }
            }
        } finally {
            g.dispose();
        }
    }

    private static String axisLabel(double value) {
        return String.format(Locale.FRANCE, "%,.0f", value);
    }
}
