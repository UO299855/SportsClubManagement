package ips.clubmanagement.ui.auditor.cancellation;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;
import ips.clubmanagement.model.service.reservation.auditing.ReservationAuditingService;
import ips.clubmanagement.ui.auditor.AuditableScreen;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

public class CancellationAuditorScreen implements AuditableScreen {
    public static final String SCREEN_NAME = "Auditoría de cancelaciones";

    private final ReservationAuditingService auditingService =
            Factories.service.createReservationAuditingService();

    private JPanel centerPanel;
    private CancellationListPanel listPanel;
    private CancellationDetailPanel detailPanel;

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel == null) {
            initializeLayout();
        }
        return centerPanel;
    }

    @Override
    public void updateInfo(LocalDate start, LocalDate end) {
        getCenterPanel();
        detailPanel.clearSelection();
        listPanel.setReservations(auditingService.findDuring(start, end));
    }

    private void initializeLayout() {
        centerPanel = new JPanel(new BorderLayout());
        detailPanel = new CancellationDetailPanel();
        listPanel = new CancellationListPanel(this::displayReservation);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listPanel, detailPanel);
        splitPane.setResizeWeight(0.45);
        splitPane.setDividerLocation(480);
        splitPane.setContinuousLayout(true);
        centerPanel.add(splitPane, BorderLayout.CENTER);
    }

    private void displayReservation(BaseReservation reservation) {
        if (reservation == null) {
            detailPanel.clearSelection();
        } else {
            detailPanel.displayReservation(reservation);
        }
    }
}
