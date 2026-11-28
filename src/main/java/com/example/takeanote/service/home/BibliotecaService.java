package com.example.takeanote.service.home;

import com.example.takeanote.dao.AsignaturaDAO;
import com.example.takeanote.model.asignatura.Asignatura;
import com.example.takeanote.model.home.BibliotecaItem;
import com.example.takeanote.model.home.TipoBiblioteca;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BibliotecaService {

    private final AsignaturaDAO asignaturaDAO = new AsignaturaDAO();
    private final Locale localeES = new Locale("es", "ES");

    public List<BibliotecaItem> cargarItemsBiblioteca(TipoBiblioteca tipoBiblioteca, int idUsuario) {
        List<BibliotecaItem> items = new ArrayList<>();

        if (tipoBiblioteca == null || idUsuario <= 0) {
            return items;
        }

        List<Asignatura> asignaturas = asignaturaDAO.obtenerAsignaturas(idUsuario);

        for (Asignatura asignatura : asignaturas) {
            if (asignatura == null) {
                continue;
            }

            cargarDocumentosAsignatura(items, asignatura, tipoBiblioteca);
            cargarApuntesAsignatura(items, asignatura, tipoBiblioteca);
        }

        items.sort(Comparator.comparingLong(BibliotecaItem::getUltimaModificacion).reversed());

        if (tipoBiblioteca == TipoBiblioteca.RECIENTES && items.size() > 12) {
            return new ArrayList<>(items.subList(0, 12));
        }

        return items;
    }

    @Deprecated
    public List<BibliotecaItem> cargarItemsBiblioteca(TipoBiblioteca tipoBiblioteca) {
        System.err.println("cargarItemsBiblioteca(tipoBiblioteca) está obsoleto. Usa cargarItemsBiblioteca(tipoBiblioteca, idUsuario).");
        return new ArrayList<>();
    }

    private void cargarDocumentosAsignatura(List<BibliotecaItem> items,
                                            Asignatura asignatura,
                                            TipoBiblioteca tipoBiblioteca) {

        if (tipoBiblioteca != TipoBiblioteca.PDFS
                && tipoBiblioteca != TipoBiblioteca.DOCUMENTOS
                && tipoBiblioteca != TipoBiblioteca.RECIENTES) {
            return;
        }

        File carpetaDocumentos = new File("documentos/" + asignatura.getId());

        if (!carpetaDocumentos.exists() || !carpetaDocumentos.isDirectory()) {
            return;
        }

        File[] archivos = carpetaDocumentos.listFiles(File::isFile);

        if (archivos == null) {
            return;
        }

        for (File archivo : archivos) {
            String nombreArchivo = archivo.getName();
            String extension = obtenerExtensionArchivo(nombreArchivo);

            boolean esPdf = extension.equalsIgnoreCase("pdf");

            if (tipoBiblioteca == TipoBiblioteca.PDFS && !esPdf) {
                continue;
            }

            items.add(new BibliotecaItem(
                    nombreArchivo,
                    asignatura.getNombre(),
                    esPdf ? "PDF" : extension.toUpperCase(localeES),
                    archivo,
                    archivo.lastModified()
            ));
        }
    }

    private void cargarApuntesAsignatura(List<BibliotecaItem> items,
                                         Asignatura asignatura,
                                         TipoBiblioteca tipoBiblioteca) {

        if (tipoBiblioteca != TipoBiblioteca.APUNTES
                && tipoBiblioteca != TipoBiblioteca.RECIENTES) {
            return;
        }

        File archivoApuntes = new File("apuntes/" + asignatura.getId() + "/apuntes.txt");

        if (!archivoApuntes.exists() || !archivoApuntes.isFile()) {
            return;
        }

        items.add(new BibliotecaItem(
                "Apuntes de " + asignatura.getNombre(),
                asignatura.getNombre(),
                "Apunte",
                archivoApuntes,
                archivoApuntes.lastModified()
        ));
    }

    private String obtenerExtensionArchivo(String nombreArchivo) {
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            return "Archivo";
        }

        int index = nombreArchivo.lastIndexOf(".");

        if (index == -1 || index == nombreArchivo.length() - 1) {
            return "Archivo";
        }

        return nombreArchivo.substring(index + 1);
    }
}