package ma.dentalPro.service.shared.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.Color;
import java.io.IOException;

/** Current A4 page plus the vertical cursor; shared by every printed document. */
public final class PdfWriter implements AutoCloseable {

    public static final float MARGIN = 50;
    public static final float WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;
    public static final float LOGO_SIZE = 56;
    /** Left edge of the clinic name and address: they sit to the right of the logo. */
    public static final float HEADER_X = MARGIN + LOGO_SIZE + 14;
    private static final String LOGO = "/assets/images/brand/logo.png";
    private static final float TOP = PDRectangle.A4.getHeight() - MARGIN;
    private static final Color DARK = new Color(45, 55, 65);

    private final PDDocument document;
    private final PDFont regular;
    private final PDFont bold;
    private PDPageContentStream content;
    private float y;
    private PDImageXObject logo;
    private boolean logoMissing;

    public PdfWriter(PDDocument document) throws IOException {
        this.document = document;
        this.regular = font(document, "DejaVuSans.ttf");
        this.bold = font(document, "DejaVuSans-Bold.ttf");
        next();
    }

    private static PDFont font(PDDocument document, String name) throws IOException {
        try (var stream = PdfWriter.class.getResourceAsStream("/assets/fonts/" + name)) {
            if (stream == null) throw new IOException("Police introuvable : " + name);
            return PDType0Font.load(document, stream);
        }
    }

    /**
     * Draws the clinic logo at the left margin, level with the clinic name at the current height.
     * Replace assets/images/brand/logo.png to use another logo; without the file nothing is drawn.
     */
    public void logo() throws IOException {
        if (logo == null && !logoMissing) {
            try (var stream = PdfWriter.class.getResourceAsStream(LOGO)) {
                if (stream == null) logoMissing = true;
                else logo = PDImageXObject.createFromByteArray(document, stream.readAllBytes(), "logo");
            }
        }
        if (logo != null) content.drawImage(logo, MARGIN, y - LOGO_SIZE + 18, LOGO_SIZE, LOGO_SIZE);
    }

    public float y() { return y; }

    public void move(float dy) { y += dy; }

    public void moveTo(float position) { y = position; }

    /** Writes a paragraph word by word, keeping the author's line breaks and adding pages. */
    public void paragraph(String text, float size, float x) throws IOException {
        for (var source : (text == null ? "" : text).split("\\R", -1)) {
            var line = new StringBuilder();
            for (var word : printable(source).split(" ")) {
                var candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && regular.getStringWidth(candidate) * size / 1000 > WIDTH - (x - MARGIN)) {
                    paragraphLine(line.toString(), size, x);
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            paragraphLine(line.toString(), size, x);
        }
    }

    private void paragraphLine(String line, float size, float x) throws IOException {
        if (y < 90) next();
        text(line, false, size, DARK, x);
        y -= size * 1.6f;
    }

    public void next() throws IOException {
        close();
        var page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        content = new PDPageContentStream(document, page);
        y = TOP;
    }

    /** showText fails on line breaks and on characters the font does not have. */
    private String printable(String text) {
        var result = new StringBuilder();
        (text == null ? "" : text).replaceAll("\\s+", " ").codePoints().forEach(c -> {
            try {
                regular.encode(Character.toString(c));
                result.appendCodePoint(c);
            } catch (IOException | IllegalArgumentException e) {
                result.append('?');
            }
        });
        return result.toString();
    }

    public String fit(String text, float maxWidth) throws IOException {
        var value = printable(text);
        if (regular.getStringWidth(value) * 9 / 1000 <= maxWidth) return value;
        while (!value.isEmpty() && regular.getStringWidth(value + "…") * 9 / 1000 > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "…";
    }

    public void text(String text, boolean isBold, float size, Color color, float x) throws IOException {
        content.beginText();
        content.setFont(isBold ? bold : regular, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(printable(text));
        content.endText();
    }

    public void right(String text, boolean isBold, float size, float right) throws IOException {
        var width = (isBold ? bold : regular).getStringWidth(printable(text)) * size / 1000;
        text(text, isBold, size, DARK, right - width);
    }

    public void rectangle(float bottom, float height, Color color) throws IOException {
        content.setNonStrokingColor(color);
        content.addRect(MARGIN, bottom, WIDTH, height);
        content.fill();
    }

    @Override
    public void close() throws IOException {
        if (content != null) content.close();
        content = null;
    }
}
