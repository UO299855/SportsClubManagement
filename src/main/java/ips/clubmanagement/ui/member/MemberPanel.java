package ips.clubmanagement.ui.member;

import java.util.List;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.ClubMemberWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.NavMenuElement;
import ips.clubmanagement.ui.member.map.MapScreen;
import ips.clubmanagement.ui.member.reservation.MakeReservationPanel;
import ips.clubmanagement.ui.member.course.MemberCoursesPanel;
import ips.clubmanagement.ui.member.data.MemberDataPanel;
import ips.clubmanagement.ui.member.reservation.MyReservationsPanel;
import ips.clubmanagement.ui.member.voucher.PurchaseVouchersPanel;
import ips.clubmanagement.ui.member.voucher.MyVouchersPanel;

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
                new MyVouchersPanel(this),
                new MakeReservationPanel(this),
                new MyReservationsPanel(this),
                new MemberCoursesPanel(this),
                new MemberDataPanel(this)
        );
    }

    @Override
    protected boolean useSidebarNavigation() {
        return true;
    }

    @Override
    protected String getSidebarSectionTitle() {
        return "Espacio del socio";
    }

    @Override
    protected String getSidebarMenuLabel(NavMenuElement<Member> element) {
        if (element instanceof MapScreen) return "Plano de instalaciones";
        if (element instanceof PurchaseVouchersPanel) return "Comprar bonos";
        if (element instanceof MyVouchersPanel) return "Mis bonos";
        if (element instanceof MakeReservationPanel) return "Realizar reserva";
        if (element instanceof MyReservationsPanel) return "Mis reservas";
        if (element instanceof MemberCoursesPanel) return "Mis cursillos";
        return super.getSidebarMenuLabel(element);
    }

    @Override
    protected String getSidebarUserName(Member member) {
        return member == null ? "Sin sesión" : member.getName();
    }

    @Override
    protected String getSidebarUserDetail(Member member) {
        return member == null || member.getId() == null
                ? "Socio" : "Socio · ID " + member.getId();
    }

    @Override
    public String getScreenName() {
        return SCREEN_NAME;
    }
}
