package ips.clubmanagement.ui.member;

import java.util.List;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.ClubMemberWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.ui.member.reservation.MakeReservationPanel;
import ips.clubmanagement.ui.member.voucher.PurchaseVouchersPanel;
import ips.clubmanagement.ui.member.course.MemberCoursesPanel;

public class MemberPanel extends AbstractSectionPanel<Member> {

    public static final String SCREEN_NAME = "Panel de socio";

    public MemberPanel(ClubMemberWindow window) {
        super(window);
    }

    @Override
    protected List<NavMenuElement<Member>> getMenuElements() {

        return List.of(
                new MapScreen(this),
                new PurchaseVouchersPanel(this),
                new MakeReservationPanel(this),
                new MemberCoursesPanel(this)
        );
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
