package ips.clubmanagement.ui.member.map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ips.clubmanagement.util.CollectionsUtil;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class JavaBridge {

    private final MapScreen mapScreen;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private WebEngine webEngine;
    private WebView webView;
    private boolean loaderSucceeded = false;

    public JavaBridge(MapScreen mapScreen) {
        this.mapScreen = mapScreen;
    }

    public void onFacilityClick(String facilityAlias) {
        this.mapScreen.onFacilityClick(facilityAlias);
    }

    public void requestRepaint() {
        this.mapScreen.repaintMap();
    }

    public void zoomToBounds() {
        executeScript("zoomToBounds()");
    }

    private void executeScript(String script) {
        Platform.runLater(() -> {
            if (webView != null && webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
                getWebEngine().executeScript(script);
            }
        });
    }

    private WebEngine getWebEngine() {
        if (this.webEngine != null) return this.webEngine;
        webEngine = webView.getEngine();
        JSObject window = (JSObject) webEngine.executeScript("window");
        window.setMember("javaBridge", this);
        return webEngine;
    }

    private String mapToJson(Map<?, ?> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    void jsMapLoadFacilities(Set<String> filteredAliases) {
        var supportedData = GeoJsonFetcher.fetchFacilityData();
        var filteredData = CollectionsUtil.toMap(
            supportedData
                .entrySet()
                .stream()
                .filter(entry -> filteredAliases.contains(entry.getKey())),
                Map.Entry::getKey,
                Map.Entry::getValue);

        executeScript(String.format(
                "loadFacilities(%s)",
                mapToJson(filteredData)));
    }

    public void highlight(String name) {
        executeScript(String.format(
                "highlight(\"%s\")",
                name));
    }

    void loadWebView(JFXPanel jfxPanel) {
        Platform.runLater(() -> {
            this.webView = new WebView();

            var engine = webView.getEngine();

            // Register the listener before loading the html
            engine.getLoadWorker().stateProperty().addListener(
                    (obs, oldState, newState) -> {
                        if (newState == Worker.State.SUCCEEDED) {
                            this.loaderSucceeded = true;
                        }
                    }
            );

            String path = "/ui/member/map/map.html";
            java.net.URL resourceUrl = getClass().getResource(path);

            if (resourceUrl != null) {
                engine.load(resourceUrl.toExternalForm());
            } else {
                System.err.println("No se encontró el mapa: " + path);
            }

            jfxPanel.setScene(new Scene(webView));
        });
    }
}
