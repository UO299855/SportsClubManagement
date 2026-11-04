package ips.clubmanagement.ui.member;

import java.util.List;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.ClubMemberWindow;
import ips.clubmanagement.ui.contract.AbstractIntermediateScreen;
import ips.clubmanagement.ui.contract.ChildScreen;
import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.ui.member.voucher.PurchaseVouchersPanel;

public class MemberPanel
        extends AbstractIntermediateScreen<Member> {

    public static final String SCREEN_NAME = "Panel de socio";

    public MemberPanel(ClubMemberWindow window) {
        super(window);
    }

    @Override
    protected List<ChildScreen<Member>> getMenuScreens() {
        return List.of(
                new MapScreen(this),
                new PurchaseVouchersPanel(this) // Panel compra de bonos
        );
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
