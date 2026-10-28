package ips.clubmanagement.ui.member.map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import ips.clubmanagement.ui.util.DialogUtil;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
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
        return mainPanel;
    }

    private void loadWebView() {
        Platform.runLater(() -> {
            webView = new WebView();

            var engine = webView.getEngine();

            // Register the listener before loading the html
            engine.getLoadWorker().stateProperty().addListener(
                    (obs, oldState, newState) -> {
                        if (newState == Worker.State.SUCCEEDED) {
                            javaBridge.jsMapLoadFacilities();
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


    public class JavaBridge {

        private final ObjectMapper objectMapper = new ObjectMapper();
        private final GeoJsonFetcher geoJsonFetcher = new GeoJsonFetcher();

        private JSObject jsWindow;
        private WebEngine webEngine;

        public void onFacilityClick(String facilityAlias) {
            System.out.println("Click en: " + facilityAlias);
        }

        public void requestRepaint() {
            if (fxPanel != null) {
                fxPanel.repaint();
            }
        }

        private void executeScript(String script) {
            Platform.runLater(() -> {
                if (webView != null && webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                    getWebEngine().executeScript(script);
                }
            });
        }

        private WebEngine getWebEngine() {
            if(this.webEngine != null) return this.webEngine;
            webEngine = webView.getEngine();
            JSObject window = (JSObject) webEngine.executeScript("window");
            window.setMember("javaBridge", this);
            return webEngine;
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