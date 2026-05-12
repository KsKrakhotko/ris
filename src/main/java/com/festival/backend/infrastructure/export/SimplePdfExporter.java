package com.festival.backend.infrastructure.export;

import com.festival.backend.domain.exception.DomainException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class SimplePdfExporter {

    public byte[] build(String title, List<String> lines) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDFont font = loadUnicodeFont(doc);
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            float margin = 48f;
            float y = page.getMediaBox().getHeight() - margin;
            float width = page.getMediaBox().getWidth() - margin * 2;
            float titleSize = 15f;
            float textSize = 11f;
            float lineHeight = 15f;

            PDPageContentStream cs = new PDPageContentStream(doc, page);
            cs.beginText();
            cs.setFont(font, titleSize);
            cs.newLineAtOffset(margin, y);
            cs.showText(nullSafe(title));
            cs.endText();
            y -= 26f;

            cs.beginText();
            cs.setFont(font, textSize);
            cs.newLineAtOffset(margin, y);
            for (String line : lines) {
                for (String wrapped : wrap(font, textSize, nullSafe(line), width)) {
                    if (y <= margin + lineHeight) {
                        cs.endText();
                        cs.close();
                        page = new PDPage(PDRectangle.A4);
                        doc.addPage(page);
                        cs = new PDPageContentStream(doc, page);
                        y = page.getMediaBox().getHeight() - margin;
                        cs.beginText();
                        cs.setFont(font, textSize);
                        cs.newLineAtOffset(margin, y);
                    } else {
                        cs.newLineAtOffset(0, -lineHeight);
                        y -= lineHeight;
                    }
                    cs.showText(wrapped);
                }
            }
            cs.endText();
            cs.close();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new DomainException("Не удалось сформировать PDF: " + ex.getMessage());
        }
    }

    private PDFont loadUnicodeFont(PDDocument doc) throws IOException {
        for (String p : List.of(
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/calibri.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                "/usr/share/fonts/dejavu/DejaVuSans.ttf")) {
            Path path = Path.of(p);
            if (Files.exists(path)) {
                return PDType0Font.load(doc, Files.newInputStream(path));
            }
        }
        throw new DomainException("Не найден шрифт с поддержкой кириллицы для генерации PDF");
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static List<String> wrap(PDFont font, float size, String text, float maxWidth) throws IOException {
        if (text.isBlank()) return List.of("");
        String[] words = text.split("\\s+");
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            float w = font.getStringWidth(candidate) / 1000f * size;
            if (w <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }
}
