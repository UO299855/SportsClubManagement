package ips.clubmanagement.ui.util;

import javax.swing.JFileChooser;
import java.awt.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Utilidades para mostrar exploradores de archivos.
 */
public final class FileChooserUtil {

    private FileChooserUtil() {
    }

    /**
     * Muestra un explorador para elegir la carpeta donde guardar un fichero.
     *
     * @param parent componente padre del diálogo.
     * @param title título del diálogo.
     * @param initialDirectory carpeta que se muestra al abrir el explorador.
     * @return la carpeta seleccionada, o vacío si el usuario cancela.
     */
    public static Optional<Path> chooseDirectory(
            Component parent,
            String title,
            Path initialDirectory) {

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);

        Path startDirectory = initialDirectory;
        if (startDirectory == null || !Files.isDirectory(startDirectory)) {
            startDirectory = Path.of(System.getProperty("user.home", "."));
        }
        if (Files.isDirectory(startDirectory)) {
            chooser.setCurrentDirectory(startDirectory.toFile());
        }

        if (chooser.showDialog(parent, "Seleccionar carpeta") != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }

        return Optional.of(chooser.getSelectedFile().toPath());
    }
}
