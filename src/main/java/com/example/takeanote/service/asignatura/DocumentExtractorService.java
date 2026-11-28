package com.example.takeanote.service.asignatura;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class DocumentExtractorService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB
    private static final int MAX_PDF_PAGES = 25;

    public String extractTextFromFile(File file) {
        if (file == null || !file.exists() || !file.isFile()) {
            return "";
        }

        if (file.length() > MAX_FILE_SIZE_BYTES) {
            System.err.println("Archivo demasiado grande para procesar con IA: " + file.getName());
            return "";
        }

        String name = file.getName().toLowerCase();

        try {
            if (name.endsWith(".txt")) {
                return Files.readString(file.toPath(), StandardCharsets.UTF_8).trim();
            }

            if (name.endsWith(".pdf")) {
                return extractTextFromPdf(file).trim();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "";
    }

    private String extractTextFromPdf(File file) {
        try (PDDocument document = Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();

            int totalPages = document.getNumberOfPages();
            int endPage = Math.min(totalPages, MAX_PDF_PAGES);

            stripper.setStartPage(1);
            stripper.setEndPage(endPage);

            return stripper.getText(document);

        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }
}