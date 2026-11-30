package ips.clubmanagement.ui.auditor.facilities;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.entity.VoucherUse;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.ui.auditor.AuditableScreen;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class FacilityUseScreen implements AuditableScreen {
    public final String SCREEN_NAME = "Uso de las instalaciones";

    private final VoucherService voucherService = Factories.service.createVoucherService();

    private JPanel centerPanel;
    private VoucherUseAuditPanel voucherUsePanel;
    private List<VoucherUse> voucherUses;

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public String getResultsFileName() {
        return "usage.json";
    }

    @Override
    public Object getResults() {
        return voucherUses;
    }

    private void updateVoucherUseInfo(List<VoucherUse> voucherUses) {
        if (voucherUsePanel != null) {
            voucherUsePanel.setVoucherUses(voucherUses);
        }
    }

    @Override
    public void updateInfo(LocalDate start, LocalDate end) {
        getCenterPanel();
        this.voucherUses = voucherService.findDuring(start, end);
        updateVoucherUseInfo(voucherUses);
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
        this.voucherUsePanel = new VoucherUseAuditPanel();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Uso de bonos", this.voucherUsePanel);

        this.centerPanel.add(tabbedPane, BorderLayout.CENTER);
    }
}