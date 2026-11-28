package com.example.takeanote.service.asignatura;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio encargado de exportar resultados generados por IA a PDF.
 *
 * IA significa Inteligencia Artificial.
 * PDF significa Portable Document Format, en español formato de documento portátil.
 */
public class IAPdfExportService {

    public File exportarResultadoPdf(
            int idAsignatura,
            String nombreAsignatura,
            String tipoMaterial,
            String resultado
    ) throws Exception {
        validarResultado(resultado);

        File carpetaDocumentos = new File("documentos/" + idAsignatura);

        if (!carpetaDocumentos.exists()) {
            carpetaDocumentos.mkdirs();
        }

        File pdfFile = new File(
                carpetaDocumentos,
                crearNombrePdf(nombreAsignatura, tipoMaterial)
        );

        crearPdfTextoIA(
                pdfFile,
                nombreAsignatura,
                tipoMaterial,
                resultado
        );

        return pdfFile;
    }

    private void validarResultado(String resultado) {
        if (resultado == null || resultado.isBlank()) {
            throw new IllegalArgumentException("No hay resultado de IA para guardar.");
        }
    }

    private String crearNombrePdf(String nombreAsignatura, String tipoMaterial) {
        String asignatura = normalizarNombreArchivo(nombreAsignatura);
        String modo = normalizarNombreArchivo(tipoMaterial);

        String fecha = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));

        return "ia-" + modo + "-" + asignatura + "-" + fecha + ".pdf";
    }

    private void crearPdfTextoIA(
            File destino,
            String nombreAsignatura,
            String tipoMaterial,
            String resultado
    ) throws Exception {
        PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            float margin = 50;
            float yStart = page.getMediaBox().getHeight() - margin;
            float y = yStart;
            float width = page.getMediaBox().getWidth() - (2 * margin);
            float leading = 16;

            PDPageContentStream content = new PDPageContentStream(document, page);

            content.beginText();
            content.setFont(fontBold, 16);
            content.newLineAtOffset(margin, y);
            content.showText(limpiarTextoPdf("Resultado IA - " + nombreAsignatura));
            content.endText();

            y -= 26;

            content.beginText();
            content.setFont(fontRegular, 10);
            content.newLineAtOffset(margin, y);
            content.showText(limpiarTextoPdf("Tipo de material: " + tipoMaterial));
            content.endText();

            y -= 16;

            content.beginText();
            content.setFont(fontRegular, 10);
            content.newLineAtOffset(margin, y);
            content.showText(limpiarTextoPdf(
                    "Fecha: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            ));
            content.endText();

            y -= 28;

            List<String> lineas = dividirTextoParaPdf(resultado, width, 11, fontRegular);

            for (String linea : lineas) {
                if (y <= margin) {
                    content.close();

                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);

                    content = new PDPageContentStream(document, page);
                    y = yStart;
                }

                content.beginText();
                content.setFont(fontRegular, 11);
                content.newLineAtOffset(margin, y);
                content.showText(limpiarTextoPdf(linea));
                content.endText();

                y -= leading;
            }

            content.close();
            document.save(destino);
        }
    }

    private List<String> dividirTextoParaPdf(
            String texto,
            float anchoMaximo,
            int fontSize,
            PDType1Font font
    ) throws Exception {
        List<String> lineasFinales = new ArrayList<>();

        String[] parrafos = texto == null
                ? new String[]{""}
                : texto.split("\\R");

        for (String parrafo : parrafos) {
            if (parrafo == null || parrafo.isBlank()) {
                lineasFinales.add("");
                continue;
            }

            String[] palabras = parrafo.trim().split("\\s+");
            StringBuilder lineaActual = new StringBuilder();

            for (String palabra : palabras) {
                String prueba = lineaActual.isEmpty()
                        ? palabra
                        : lineaActual + " " + palabra;

                float anchoTexto = font.getStringWidth(limpiarTextoPdf(prueba)) / 1000 * fontSize;

                if (anchoTexto > anchoMaximo && !lineaActual.isEmpty()) {
                    lineasFinales.add(lineaActual.toString());
                    lineaActual = new StringBuilder(palabra);
                } else {
                    lineaActual = new StringBuilder(prueba);
                }
            }

            if (!lineaActual.isEmpty()) {
                lineasFinales.add(lineaActual.toString());
            }
        }

        return lineasFinales;
    }

    private String limpiarTextoPdf(String texto) {
        if (texto == null) {
            return "";
        }

        return texto
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("‘", "'")
                .replace("’", "'")
                .replace("—", "-")
                .replace("–", "-")
                .replace("•", "-")
                .replace("…", "...")
                .replace("\t", " ")
                .replaceAll("[\\p{So}\\p{Cn}]", "");
    }

    private String normalizarNombreArchivo(String texto) {
        if (texto == null || texto.isBlank()) {
            return "sin-nombre";
        }

        String limpio = texto
                .trim()
                .toLowerCase()
                .replaceAll("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑüÜäÄöÖß]+", "-")
                .replaceAll("^-+", "")
                .replaceAll("-+$", "");

        return limpio.isBlank() ? "sin-nombre" : limpio;
    }
}