package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;

import java.util.ArrayList;
import java.util.List;

public class ReceiptManagementPanel extends AbstractIntermediateScreen {

    public static final String SCREEN_NAME = "Gestión de recibos";

    private List<ChildScreen> menuScreens;

    public ReceiptManagementPanel(ClubManagementWindow window) {
        super(window);
    }

    public ReceiptManagementPanel(AbstractIntermediateScreen parent) {
        super(parent);
    }

    @Override
    protected List<ChildScreen> getMenuScreens() {
        if (this.menuScreens != null) {
            return this.menuScreens;
        }

        menuScreens = new ArrayList<>();
        menuScreens.add(new GenerateReceiptsPanel(this));
        menuScreens.add(new ConsultReceiptsPanel(this));
        menuScreens.add(new CreateReceiptBatchPanel(this));
        menuScreens.add(new ConsultReceiptBatchesPanel(this));
        return menuScreens;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
