package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.DialogUtil;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MapScreen extends AbstractReturnScreen {

    private JPanel mainPanel;
    private JFXPanel fxPanel;
    private WebView webView;

    public MapScreen(ParentScreen parent) {
        super(parent);
    }

    @Override
    public void onShow(Employee employee) {
        // Si necesitas refrescar algo al mostrar
    }

    @Override
    protected JPanel getCenterPanel() {
        if (mainPanel != null) return mainPanel;

        mainPanel = new JPanel(new BorderLayout());
        fxPanel = new JFXPanel();
        fxPanel.setPreferredSize(new Dimension(800, 600));

        Platform.runLater(() -> {
            this.webView = new WebView();
            String path = "/ui/member/map/map.html";
            java.net.URL resourceUrl = getClass().getResource(path);
            if (resourceUrl != null) {
                webView.getEngine().load(resourceUrl.toExternalForm());
            } else {
                System.err.println("No se encontró el mapa de las instalaciones");
            }

            Scene scene = new Scene(webView);
            fxPanel.setScene(scene);
        });

        mainPanel.add(fxPanel, BorderLayout.CENTER);
        JButton button = new JButton("Cargar instalaciones");
        button.addActionListener(e -> {
            String fileName = DialogUtil.readString("Instalación a cargar");
            recargarMapaInstalaciones(fileName);
        });
        mainPanel.add(button, BorderLayout.SOUTH);
        return mainPanel;
    }

    @Override
    public String getScreenTitle() {
        return "Plano interactivo de las instalaciones";
    }

    /**
     * Carga el archivo GeoJSON y se lo envía a JavaScript
     */
    public void recargarMapaInstalaciones(String fileName) {
        // Leer el archivo .geojson desde el classpath o generarlo por código
        String geoJsonContent = leerArchivoGeoJson(
                "/ui/member/map/" + fileName + ".geojson");

        if (geoJsonContent == null || geoJsonContent.isBlank()) {
            return;
        }

        // Ejecutar la llamada dentro del hilo de JavaFX
        Platform.runLater(() -> {
            if (webView != null && webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                // Pasamos el contenido JSON a la función JS expuesta por map.js
                // Usar JSON.parse evita problemas con caracteres especiales o saltos de línea
                JSObject window = (JSObject) webView.getEngine().executeScript("window");
                String script = String.format("cargarInstalaciones(%s);", geoJsonContent);

                webView.getEngine().executeScript(script);
            }
        });
    }

    /**
     * Utilidad para leer un archivo del classpath a String
     */
    private String leerArchivoGeoJson(String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("No se encontró el recurso GeoJSON: " + resourcePath);
                return null;
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("Error leyendo el archivo GeoJSON: " + e.getMessage());
            return null;
        }
    }
}