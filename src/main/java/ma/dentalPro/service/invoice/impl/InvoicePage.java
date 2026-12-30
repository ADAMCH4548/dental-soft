package ma.dentalPro.service.invoice.impl;

import java.awt.Color;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

final class InvoicePage implements AutoCloseable {
    static final float MARGIN = 50, HEADER_X = 120, WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;
    private final PDDocument doc;
    private final PDType0Font regular, bold;
    private PDPageContentStream stream;
    private float y;

    InvoicePage(PDDocument doc) throws IOException {
        this.doc = doc;
        regular = font("DejaVuSans.ttf");
        bold = font("DejaVuSans-Bold.ttf");
        next();
    }

    private PDType0Font font(String name) throws IOException {
        try (var in = InvoicePage.class.getResourceAsStream("/assets/fonts/" + name)) {
            if (in == null) throw new IOException("Police introuvable : " + name);
            return PDType0Font.load(doc, in);
        }
    }

    void next() throws IOException {
        close();
        var page = new PDPage(PDRectangle.A4);
        doc.addPage(page);
        stream = new PDPageContentStream(doc, page);
        y = PDRectangle.A4.getHeight() - 65;
    }

    void logo() throws IOException {
        try (var in = InvoicePage.class.getResourceAsStream("/assets/images/brand/logo.png")) {
            if (in != null) stream.drawImage(PDImageXObject.createFromByteArray(doc,
                    in.readAllBytes(), "logo"), MARGIN, y - 38, 56, 56);
        }
    }

    float y() { return y; }
    void move(float dy) { y += dy; }
    void moveTo(float position) { y = position; }

    void rectangle(float bottom, float height, Color color) throws IOException {
        stream.setNonStrokingColor(color);
        stream.addRect(MARGIN, bottom, WIDTH, height);
        stream.fill();
    }

    String fit(String value, float width) throws IOException {
        String text = value == null ? "" : value.replaceAll("\\p{Cntrl}", " ");
        if (regular.getStringWidth(text) * 0.009f <= width) return text;
        while (!text.isEmpty() && regular.getStringWidth(text + "…") * 0.009f > width)
            text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
        return text + "…";
    }

    void text(String value, boolean strong, float size, Color color, float x) throws IOException {
        stream.beginText();
        stream.setFont(strong ? bold : regular, size);
        stream.setNonStrokingColor(color);
        stream.newLineAtOffset(x, y);
        stream.showText(value);
        stream.endText();
    }

    void right(String value, boolean strong, float size, float right) throws IOException {
        float length = (strong ? bold : regular).getStringWidth(value) * size / 1000;
        text(value, strong, size, Color.BLACK, right - length);
    }

    public void close() throws IOException {
        if (stream != null) stream.close();
        stream = null;
    }
}
