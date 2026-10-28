package ips.clubmanagement.ui.member.map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Map;

public class MapScreen extends AbstractReturnScreen {

    private JPanel mainPanel;
    private JFXPanel fxPanel;
    private WebView webView;

    private final JavaBridge javaBridge = new JavaBridge();

    public MapScreen(ParentScreen parent) {
        super(parent,true); initCenterPanel();
    }


    @Override
    protected JPanel getCenterPanel() {
        if (mainPanel != null) return mainPanel;

        mainPanel = new JPanel(new BorderLayout());
        fxPanel = new JFXPanel();
        fxPanel.setPreferredSize(new Dimension(800, 600));

        loadWebView();

        mainPanel.add(fxPanel, BorderLayout.CENTER);
        JButton button = new JButton("Cargar instalaciones");
        button.addActionListener(e -> {
            String name = DialogUtil.readString("Instalación a mostrar");
            this.javaBridge.highlight(name);
        });
        mainPanel.add(button, BorderLayout.SOUTH);
        this.javaBridge.jsMapLoadFacilities();
        return mainPanel;
    }

    private void loadWebView() {
        Platform.runLater(() -> {
            webView = new WebView();

            var engine = webView.getEngine();

            // Registrar el listener ANTES de cargar el HTML.
            engine.getLoadWorker().stateProperty().addListener(
                    (obs, oldState, newState) -> {
                        if (newState == Worker.State.SUCCEEDED) {
                            System.out.println("HTML del mapa cargado correctamente.");

                            // Ejecutar cuando el documento esté cargado.
                            javaBridge.jsMapLoadFacilities();
                        } else if (newState == Worker.State.FAILED) {
                            System.err.println("Error al cargar map.html");

                            if (engine.getLoadWorker().getException() != null) {
                                engine.getLoadWorker().getException()
                                        .printStackTrace();
                            }
                        }
                    }
            );

            String path = "/ui/member/map/map.html";
            java.net.URL resourceUrl = getClass().getResource(path);

            if (resourceUrl != null) {
                System.out.println("Ruta del mapa: " + resourceUrl);
                engine.load(resourceUrl.toExternalForm());
            } else {
                System.err.println("No se encontró el mapa: " + path);
            }

            fxPanel.setScene(new Scene(webView));
        });
    }

    @Override
    public String getScreenTitle() {
        return "Plano interactivo de las instalaciones";
    }



// String script = String.format("cargarInstalaciones(%s);", geoJsonContent);
    private class JavaBridge {

        private final ObjectMapper objectMapper = new ObjectMapper();
        private final GeoJsonFetcher geoJsonFetcher = new GeoJsonFetcher();

        private void executeScript(String script) {
            Platform.runLater(() -> {
                if (webView != null && webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                    // Pasamos el contenido JSON a la función JS expuesta por map.js
                    // Usar JSON.parse evita problemas con caracteres especiales o saltos de línea
                    JSObject window = (JSObject) webView.getEngine().executeScript("window");
                    webView.getEngine().executeScript(script);
                }
            });
        }

        private String mapToJson(Map<?,?> map) {
            try {
                return objectMapper.writeValueAsString(map);
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        }

        public void jsMapLoadFacilities() {
            String mapArg = mapToJson(geoJsonFetcher.fetchFacilityData());
            executeScript(String.format(
                    "loadFacilities(%s)",
                    mapArg));
        }

        public void highlight(String name) {
            executeScript(String.format(
                    "highlight(\"%s\")",
                    name));
        }
    }
}