package com.example.takeanote.controller.asignatura.ia;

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
import java.util.Locale;

public final class AiPdfExporter {

    private static final float MARGIN = 50f;
    private static final float TITLE_SIZE = 17f;
    private static final float META_SIZE = 10f;
    private static final float BODY_SIZE = 11f;
    private static final float LINE_HEIGHT = 16f;

    private AiPdfExporter() {
    }

    public static File guardarResultadoEnPdf(
            int idAsignatura,
            String nombreAsignatura,
            AiStudioMode mode,
            String nombreModo,
            String resultado
    ) throws Exception {

        if (resultado == null || resultado.isBlank()) {
            throw new IllegalArgumentException("No hay resultado para guardar.");
        }

        File carpetaDocumentos = new File("documentos/" + idAsignatura);

        if (!carpetaDocumentos.exists() && !carpetaDocumentos.mkdirs()) {
            throw new IllegalStateException("No se pudo crear la carpeta de documentos.");
        }

        String modoFinal = nombreModo == null || nombreModo.isBlank()
                ? obtenerNombreModoSeguro(mode)
                : nombreModo.trim();

        String asignaturaFinal = nombreAsignatura == null || nombreAsignatura.isBlank()
                ? "Asignatura"
                : nombreAsignatura.trim();

        File pdf = new File(
                carpetaDocumentos,
                crearNombrePdf(asignaturaFinal, modoFinal)
        );

        crearPdf(pdf, asignaturaFinal, modoFinal, resultado);

        return pdf;
    }

    private static String obtenerNombreModoSeguro(AiStudioMode mode) {
        if (mode == null) {
            return "Material IA";
        }

        return switch (mode) {
            case SUMMARY -> "Resumen";
            case PRESENTATION -> "Presentación";
            case MIND_MAP -> "Mapa mental";
            case FLASHCARDS -> "Tarjetas didácticas";
            case QUIZ -> "Cuestionario";
        };
    }

    private static String crearNombrePdf(String nombreAsignatura, String nombreModo) {
        String asignatura = normalizarNombreArchivo(nombreAsignatura);
        String modo = normalizarNombreArchivo(nombreModo);

        String fecha = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));

        return "ia-" + modo + "-" + asignatura + "-" + fecha + ".pdf";
    }

    private static void crearPdf(
            File destino,
            String nombreAsignatura,
            String nombreModo,
            String resultado
    ) throws Exception {

        PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            float yStart = page.getMediaBox().getHeight() - MARGIN;
            float y = yStart;
            float width = page.getMediaBox().getWidth() - (2 * MARGIN);

            PDPageContentStream content = new PDPageContentStream(document, page);

            try {
                y = escribirLinea(
                        content,
                        fontBold,
                        TITLE_SIZE,
                        MARGIN,
                        y,
                        "Resultado IA - " + nombreAsignatura
                );

                y -= 8;

                y = escribirLinea(
                        content,
                        fontRegular,
                        META_SIZE,
                        MARGIN,
                        y,
                        "Tipo de material: " + nombreModo
                );

                y = escribirLinea(
                        content,
                        fontRegular,
                        META_SIZE,
                        MARGIN,
                        y,
                        "Fecha: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                );

                y -= 14;

                List<String> lineas = dividirTexto(resultado, width, BODY_SIZE, fontRegular);

                for (String linea : lineas) {
                    if (y <= MARGIN) {
                        content.close();

                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);

                        content = new PDPageContentStream(document, page);
                        y = yStart;
                    }

                    if (linea == null || linea.isBlank()) {
                        y -= LINE_HEIGHT;
                        continue;
                    }

                    boolean titulo = pareceTitulo(linea);
                    PDType1Font fuente = titulo ? fontBold : fontRegular;
                    float size = titulo ? META_SIZE + 1 : BODY_SIZE;

                    y = escribirLinea(content, fuente, size, MARGIN, y, linea);

                    if (titulo) {
                        y -= 3;
                    } else {
                        y -= 2;
                    }
                }
            } finally {
                content.close();
            }

            document.save(destino);
        }
    }

    private static float escribirLinea(
            PDPageContentStream content,
            PDType1Font font,
            float size,
            float x,
            float y,
            String text
    ) throws Exception {

        String textoSeguro = limpiarTextoPdf(text);

        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(textoSeguro);
        content.endText();

        return y - LINE_HEIGHT;
    }

    private static List<String> dividirTexto(
            String texto,
            float anchoMaximo,
            float fontSize,
            PDType1Font font
    ) throws Exception {

        List<String> lineasFinales = new ArrayList<>();

        if (texto == null || texto.isBlank()) {
            return lineasFinales;
        }

        for (String parrafo : dividirEnLineas(texto)) {
            if (parrafo == null || parrafo.isBlank()) {
                lineasFinales.add("");
                continue;
            }

            List<String> palabras = dividirEnPalabras(parrafo.trim());
            StringBuilder lineaActual = new StringBuilder();

            for (String palabra : palabras) {
                String palabraLimpia = limpiarTextoPdf(palabra);

                if (palabraLimpia.isBlank()) {
                    continue;
                }

                String prueba = lineaActual.isEmpty()
                        ? palabraLimpia
                        : lineaActual + " " + palabraLimpia;

                float anchoTexto = calcularAnchoTexto(font, prueba, fontSize);

                if (anchoTexto > anchoMaximo && !lineaActual.isEmpty()) {
                    lineasFinales.add(lineaActual.toString());
                    lineaActual.setLength(0);

                    if (calcularAnchoTexto(font, palabraLimpia, fontSize) > anchoMaximo) {
                        lineasFinales.addAll(dividirPalabraLarga(
                                palabraLimpia,
                                anchoMaximo,
                                fontSize,
                                font
                        ));
                    } else {
                        lineaActual.append(palabraLimpia);
                    }

                } else if (anchoTexto > anchoMaximo) {
                    lineasFinales.addAll(dividirPalabraLarga(
                            palabraLimpia,
                            anchoMaximo,
                            fontSize,
                            font
                    ));
                    lineaActual.setLength(0);

                } else {
                    lineaActual.setLength(0);
                    lineaActual.append(prueba);
                }
            }

            if (!lineaActual.isEmpty()) {
                lineasFinales.add(lineaActual.toString());
            }
        }

        return lineasFinales;
    }

    private static List<String> dividirPalabraLarga(
            String palabra,
            float anchoMaximo,
            float fontSize,
            PDType1Font font
    ) throws Exception {

        List<String> partes = new ArrayList<>();
        StringBuilder actual = new StringBuilder();

        for (int i = 0; i < palabra.length(); i++) {
            char c = palabra.charAt(i);
            String prueba = actual.toString() + c;

            if (calcularAnchoTexto(font, prueba, fontSize) <= anchoMaximo) {
                actual.append(c);
            } else {
                if (!actual.isEmpty()) {
                    partes.add(actual.toString());
                    actual.setLength(0);
                }

                actual.append(c);
            }
        }

        if (!actual.isEmpty()) {
            partes.add(actual.toString());
        }

        return partes;
    }

    private static float calcularAnchoTexto(PDType1Font font, String texto, float fontSize) throws Exception {
        String seguro = limpiarTextoPdf(texto);
        return font.getStringWidth(seguro) / 1000f * fontSize;
    }

    private static List<String> dividirEnLineas(String texto) {
        List<String> lineas = new ArrayList<>();

        if (texto == null || texto.isEmpty()) {
            return lineas;
        }

        StringBuilder actual = new StringBuilder();

        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);

            if (c == '\n') {
                lineas.add(actual.toString());
                actual.setLength(0);
            } else if (c != '\r') {
                actual.append(c);
            }
        }

        lineas.add(actual.toString());

        return lineas;
    }

    private static List<String> dividirEnPalabras(String texto) {
        List<String> palabras = new ArrayList<>();

        if (texto == null || texto.isBlank()) {
            return palabras;
        }

        StringBuilder actual = new StringBuilder();

        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);

            if (Character.isWhitespace(c)) {
                if (!actual.isEmpty()) {
                    palabras.add(actual.toString());
                    actual.setLength(0);
                }
            } else {
                actual.append(c);
            }
        }

        if (!actual.isEmpty()) {
            palabras.add(actual.toString());
        }

        return palabras;
    }

    private static String limpiarTextoPdf(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }

        StringBuilder limpio = new StringBuilder();

        for (int i = 0; i < texto.length(); ) {
            int codePoint = texto.codePointAt(i);
            i += Character.charCount(codePoint);

            String reemplazo = reemplazarCaracterEspecial(codePoint);

            if (reemplazo != null) {
                limpio.append(reemplazo);
                continue;
            }

            int type = Character.getType(codePoint);

            if (type == Character.CONTROL
                    || type == Character.FORMAT
                    || type == Character.PRIVATE_USE
                    || type == Character.SURROGATE
                    || type == Character.UNASSIGNED
                    || type == Character.OTHER_SYMBOL
                    || type == Character.MATH_SYMBOL
                    || type == Character.CURRENCY_SYMBOL
                    || type == Character.MODIFIER_SYMBOL) {
                limpio.append(' ');
                continue;
            }

            if (codePoint <= 255) {
                limpio.appendCodePoint(codePoint);
            } else {
                limpio.append(' ');
            }
        }

        return limpiarEspaciosRepetidos(limpio.toString());
    }

    private static String reemplazarCaracterEspecial(int codePoint) {
        return switch (codePoint) {
            case '“', '”', '„' -> "\"";
            case '‘', '’' -> "'";
            case '—', '–', '−', '→', '⇒' -> "-";
            case '•', '▪', '◦', '●' -> "-";
            case '…' -> "...";
            case '×' -> "x";
            case '≤' -> "<=";
            case '≥' -> ">=";
            case '≈' -> "~";
            default -> null;
        };
    }

    private static String limpiarEspaciosRepetidos(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }

        StringBuilder resultado = new StringBuilder();
        boolean espacioAnterior = false;

        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);

            if (Character.isWhitespace(c)) {
                if (!espacioAnterior) {
                    resultado.append(' ');
                    espacioAnterior = true;
                }
            } else {
                resultado.append(c);
                espacioAnterior = false;
            }
        }

        return resultado.toString().trim();
    }

    private static boolean pareceTitulo(String linea) {
        if (linea == null || linea.isBlank()) {
            return false;
        }

        String texto = linea.trim();

        if (texto.length() > 90) {
            return false;
        }

        if (texto.endsWith(":")) {
            return true;
        }

        String lower = texto.toLowerCase(Locale.ROOT);

        return lower.startsWith("título")
                || lower.startsWith("titulo")
                || lower.startsWith("resumen")
                || lower.startsWith("ideas")
                || lower.startsWith("conceptos")
                || lower.startsWith("conclusión")
                || lower.startsWith("conclusion")
                || lower.startsWith("diapositiva")
                || lower.startsWith("slide")
                || lower.startsWith("folie")
                || lower.startsWith("pregunta")
                || lower.startsWith("question")
                || lower.startsWith("frage")
                || lower.startsWith("respuesta correcta")
                || lower.startsWith("correct answer")
                || lower.startsWith("richtige antwort")
                || lower.startsWith("tarjeta")
                || lower.startsWith("flashcard");
    }

    private static String normalizarNombreArchivo(String texto) {
        if (texto == null || texto.isBlank()) {
            return "documento";
        }

        StringBuilder sb = new StringBuilder();
        boolean lastDash = false;

        for (int i = 0; i < texto.length(); ) {
            int codePoint = texto.codePointAt(i);
            i += Character.charCount(codePoint);

            if (Character.isLetterOrDigit(codePoint)) {
                sb.appendCodePoint(codePoint);
                lastDash = false;
            } else if (!lastDash) {
                sb.append("-");
                lastDash = true;
            }
        }

        String result = sb.toString()
                .toLowerCase(Locale.ROOT)
                .trim();

        while (result.startsWith("-")) {
            result = result.substring(1);
        }

        while (result.endsWith("-")) {
            result = result.substring(0, result.length() - 1);
        }

        if (result.length() > 80) {
            result = result.substring(0, 80);
        }

        return result.isBlank() ? "documento" : result;
    }
}