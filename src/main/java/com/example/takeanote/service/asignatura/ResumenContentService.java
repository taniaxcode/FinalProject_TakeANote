package com.example.takeanote.service.asignatura;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ResumenContentService {

    private final DocumentExtractorService extractorService = new DocumentExtractorService();

    public String buildSelectedContent(int idAsignatura, List<String> selectedFileNames, boolean includeNotes, String notesText) {
        StringBuilder sb = new StringBuilder();

        if (includeNotes && notesText != null && !notesText.isBlank()) {
            sb.append("=== APUNTES ===\n");
            sb.append(notesText.trim()).append("\n\n");
        }

        File carpeta = new File("documentos/" + idAsignatura);
        if (!carpeta.exists() || !carpeta.isDirectory()) {
            return sb.toString().trim();
        }

        List<File> selectedFiles = resolveSelectedFiles(carpeta, selectedFileNames);

        for (File archivo : selectedFiles) {
            String contenido = extractorService.extractTextFromFile(archivo);

            if (!contenido.isBlank()) {
                sb.append("=== DOCUMENTO: ").append(archivo.getName()).append(" ===\n");
                sb.append(contenido).append("\n\n");
            }
        }

        return sb.toString().trim();
    }

    private List<File> resolveSelectedFiles(File carpeta, List<String> selectedFileNames) {
        List<File> result = new ArrayList<>();

        if (selectedFileNames == null || selectedFileNames.isEmpty()) {
            return result;
        }

        for (String fileName : selectedFileNames) {
            File file = new File(carpeta, fileName);
            if (file.exists() && file.isFile()) {
                result.add(file);
            }
        }

        return result;
    }
}