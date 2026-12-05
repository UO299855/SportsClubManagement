package clubmanagement.ui.auditor.facilities;

import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Auditor;
import clubmanagement.model.entity.VoucherUse;
import clubmanagement.model.service.voucher.VoucherService;
import clubmanagement.ui.auditor.AuditableScreen;
import clubmanagement.ui.contract.AbstractTerminalScreen;
import clubmanagement.ui.contract.HostPanel;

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
    public String getResultsFolderName() {
        return "usage";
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
