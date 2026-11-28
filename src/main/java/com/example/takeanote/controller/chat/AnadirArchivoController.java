package com.example.takeanote.controller.chat;

import com.example.takeanote.Session;
import com.example.takeanote.dao.DocumentoDAO;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox; // Asumo que usas un VBox como contenedor principal
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class AnadirArchivoController {

    @FXML private VBox mainContainer; // Asegúrate de que tu FXML tenga este fx:id en el nodo raíz

    private final DocumentoDAO documentoDAO = new DocumentoDAO();

    // Directorio donde se guardarán físicamente los archivos
    private final String UPLOAD_DIR = System.getProperty("user.home") + "/TakeANote/uploads/";

    // El ID que recibimos de la sala (ya es int, no necesita conversión)
    private String idSalaActual;

    public void setIdSalaActual(String id) { // Ahora recibe String
        this.idSalaActual = id;
    }

    @FXML
    private void onUploadFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleccionar archivo para compartir");

        // Obtenemos la ventana actual para el diálogo
        Stage stage = (Stage) mainContainer.getScene().getWindow();
        File selected = fc.showOpenDialog(stage);

        // Verificamos que se haya seleccionado un archivo y que tengamos el ID de la sala
        if (selected != null && idSalaActual != null) {
            try {
                // 1. Crear directorio si no existe
                File directory = new File(UPLOAD_DIR);
                if (!directory.exists()) directory.mkdirs();

                // 2. Definir destino físico
                File dest = new File(UPLOAD_DIR + System.currentTimeMillis() + "_" + selected.getName());

                // 3. Copiar archivo al servidor local (carpeta uploads)
                Files.copy(selected.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

                // 4. Preparar datos para el DAO (coincidiendo con tu DocumentoDAO.java)
                String nombre = selected.getName();
                String tipo = getExtension(selected);
                String rutaAbsoluta = dest.getAbsolutePath();
                int idUsuario = (int) Session.getUser().getId(); // Cast simple a int

                // 5. Llamada exacta a tu método guardarArchivo(String, String, String, int, int)
                documentoDAO.guardarArchivo(
                        nombre,
                        tipo,
                        rutaAbsoluta,
                        idSalaActual, 
                        idUsuario
                );

                // 6. Cerrar la ventanita tras subir el archivo
                stage.close();

            } catch (IOException e) {
                System.err.println("Error al copiar el archivo físico");
                e.printStackTrace();
            }
        } else {
            System.err.println("Error: No se seleccionó archivo o ID de sala inválido.");
        }
    }

    private String getExtension(File f) {
        String name = f.getName();
        int lastIndex = name.lastIndexOf(".");
        return (lastIndex == -1) ? "desconocido" : name.substring(lastIndex + 1);
    }
}