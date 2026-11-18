package ips.clubmanagement.ui.auditor.facilities;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.entity.VoucherUse;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class FacilityUseScreen extends AbstractTerminalScreen<Auditor> {
    public final String SCREEN_NAME = "Uso de las instalaciones";

    private final VoucherService voucherService = Factories.service.createVoucherService();

    private JPanel centerPanel;
    private VoucherUseAuditPanel voucherUsePanel;

    public FacilityUseScreen(HostPanel<Auditor> hostPanel) {
        super(hostPanel);
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public void onShow(Auditor a) {
        getCenterPanel();
        var voucherUses = voucherService.findAllUsages();
        updateVoucherUseInfo(voucherUses);
    }

    private void updateVoucherUseInfo(List<VoucherUse> voucherUses) {
        if (voucherUsePanel != null) {
            voucherUsePanel.setVoucherUses(voucherUses);
        }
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