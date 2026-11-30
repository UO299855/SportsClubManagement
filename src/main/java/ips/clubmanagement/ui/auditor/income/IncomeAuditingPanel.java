package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.service.income.IncomeService;
import ips.clubmanagement.ui.auditor.AuditableScreen;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class IncomeAuditingPanel implements AuditableScreen {
    public static final String SCREEN_NAME = "Auditoría de ingresos";
    private final IncomeService incomeService = Factories.service.createIncomeService();

    private JPanel centerPanel;
    private ForeseenIncomeListPanel listPanel;
    private ForeseenIncomeDetailPanel detailPanel;
    private List<ForeseenIncome> relevantIncomeInfo;

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public String getResultsFileName() {
        return "income.json";
    }

    @Override
    public Object getResults() {
        return relevantIncomeInfo;
    }

    @Override
    public void updateInfo(LocalDate start, LocalDate end) {
        getCenterPanel(); // Ensure components are initialized
        detailPanel.clearSelection();
        relevantIncomeInfo = this.incomeService.finInTimeInterval(start, end);
        listPanel.setIncomes(relevantIncomeInfo);
    }

    @Override
    public JPanel getCenterPanel() {
        if (this.centerPanel != null) {
            return this.centerPanel;
        }
        initializeLayout();
        return this.centerPanel;
    }

    private void initializeLayout() {
        this.centerPanel = new JPanel(new BorderLayout());

        this.detailPanel = new ForeseenIncomeDetailPanel();
        this.listPanel = new ForeseenIncomeListPanel(this::onIncomeSelected);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listPanel, detailPanel);
        splitPane.setResizeWeight(0.5);
        splitPane.setDividerLocation(550);
        splitPane.setContinuousLayout(true);

        this.centerPanel.add(splitPane, BorderLayout.CENTER);
    }

    private void onIncomeSelected(ForeseenIncome selectedIncome) {
        if (selectedIncome == null) {
            detailPanel.clearSelection();
        } else {
            detailPanel.displayIncome(selectedIncome);
        }
    }

}