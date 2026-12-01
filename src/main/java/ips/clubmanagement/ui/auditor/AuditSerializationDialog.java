package ips.clubmanagement.ui.auditor;

import ips.clubmanagement.ui.util.DialogUtil;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;

public final class AuditSerializationDialog extends JDialog {

    private static final int CLOSE_DELAY_MILLIS = 700;

    private final JLabel statusLabel = new JLabel("Serializando...", SwingConstants.CENTER);
    private final JProgressBar progressBar = new JProgressBar();
    private boolean serializationFinished;

    private AuditSerializationDialog(Window owner) {
        super(owner, "Descarga de resultados", Dialog.ModalityType.APPLICATION_MODAL);
        initializeLayout();
    }

    public static void show(Component parent, AuditSerializationWorker worker) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        AuditSerializationDialog dialog = new AuditSerializationDialog(owner);
        dialog.listenTo(worker);
        worker.execute();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    private void initializeLayout() {
        JLabel icon = new JLabel(javax.swing.UIManager.getIcon("OptionPane.informationIcon"));
        icon.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));

        JLabel title = new JLabel("Preparando la descarga");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));

        JPanel textPanel = new JPanel(new BorderLayout(0, 5));
        textPanel.add(title, BorderLayout.NORTH);
        textPanel.add(statusLabel, BorderLayout.CENTER);

        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(260, 12));

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        content.add(textPanel, BorderLayout.NORTH);
        content.add(progressBar, BorderLayout.SOUTH);
        content.add(icon, BorderLayout.WEST);

        setContentPane(content);
        setSize(380, 150);
        setResizable(false);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (serializationFinished) {
                    dispose();
                }
            }
        });
    }

    private void listenTo(AuditSerializationWorker worker) {
        worker.addPropertyChangeListener(event -> {
            if (!"state".equals(event.getPropertyName())
                    || event.getNewValue() != javax.swing.SwingWorker.StateValue.DONE) {
                return;
            }

            try {
                worker.get();
                showFinishedState();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                showError();
            } catch (ExecutionException exception) {
                showError();
            }
        });
    }

    private void showFinishedState() {
        serializationFinished = true;
        statusLabel.setText("La descarga ha terminado.");
        progressBar.setIndeterminate(false);
        progressBar.setValue(100);

        Timer closeTimer = new Timer(CLOSE_DELAY_MILLIS, event -> dispose());
        closeTimer.setRepeats(false);
        closeTimer.start();
    }

    private void showError() {
        dispose();
        DialogUtil.showError(
                getOwner(),
                "No se han podido guardar los resultados",
                "Error");
    }
}
