package ips.clubmanagement.ui.member.map;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import netscape.javascript.JSObject;

import javax.swing.*;
import java.awt.*;

public class MapScreen extends AbstractReturnScreen {

    private JPanel mainPanel;
    private JFXPanel fxPanel;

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
            WebView webView = new WebView();

            // Escuchar cuando finalice la carga del HTML para inyectar el objeto puente de Java
            webView.getEngine().getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
                if (newState == Worker.State.SUCCEEDED) {
                    JSObject window = (JSObject) webView.getEngine().executeScript("window");
                    window.setMember("javaBridge", new JavaBridge());
                }
            });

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
        return mainPanel;
    }

    @Override
    public String getScreenTitle() {
        return "Plano interactivo de las instalaciones";
    }

    /**
     * Clase puente para recibir avisos de JavaScript sin bloquear el hilo de Swing.
     */
    public class JavaBridge {
        public void requestRepaint() {
            // Se ejecuta de forma asíncrona sin bloquear con Thread.sleep
            SwingUtilities.invokeLater(() -> {
                // Timer de Swing (200ms) para esperar a que Leaflet termine de renderizar los tiles
                Timer timer = new Timer(200, e -> {
                    if (fxPanel != null) {
                        fxPanel.revalidate();
                        fxPanel.repaint();
                    }
                });
                timer.setRepeats(false);
                timer.start();
            });
        }
    }
}