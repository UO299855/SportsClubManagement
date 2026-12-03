package ips.clubmanagement.ui.auditor.memberdata;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;
import ips.clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import ips.clubmanagement.ui.auditor.AuditableScreen;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;

public class MemberDataAuditorScreen implements AuditableScreen {
    public static final String SCREEN_NAME = "Auditoria de datos personales";

    private final MemberDataAuditingService auditingService =
            Factories.service.createMemberDataAuditingService();

    private JPanel centerPanel;
    private DataRequestListPanel listPanel;
    private DataRequestDetailPanel detailPanel;
    private List<BaseDataRequest> relevantRequests = List.of();

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public String getResultsFolderName() {
        return "member-data";
    }

    @Override
    public Object getResults() {
        return relevantRequests;
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel == null) {
            detailPanel = new DataRequestDetailPanel();
            listPanel = new DataRequestListPanel(this::displayRequest);
            centerPanel = new JPanel(new BorderLayout());
            JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listPanel, detailPanel);
            splitPane.setResizeWeight(0.45);
            splitPane.setDividerLocation(500);
            splitPane.setContinuousLayout(true);
            centerPanel.add(splitPane, BorderLayout.CENTER);
        }
        return centerPanel;
    }

    @Override
    public void updateInfo(LocalDate start, LocalDate end) {
        getCenterPanel();
        detailPanel.clearSelection();
        relevantRequests = auditingService.findDuring(start, end);
        listPanel.setRequests(relevantRequests);
    }

    private void displayRequest(BaseDataRequest request) {
        if (request == null) {
            detailPanel.clearSelection();
        } else {
            detailPanel.displayRequest(request);
        }
    }
}
