package clubmanagement.ui.member;

import java.util.List;

import clubmanagement.model.entity.Member;
import clubmanagement.model.service.member.RectificationService;
import clubmanagement.ui.ClubMemberWindow;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.contract.NavMenuElement;
import clubmanagement.ui.member.map.MapScreen;
import clubmanagement.ui.member.reservation.MakeReservationPanel;
import clubmanagement.ui.member.course.MemberCoursesPanel;
import clubmanagement.ui.member.data.MemberDataPanel;
import clubmanagement.ui.member.data.RectificationNotificationsPanel;
import javax.swing.JOptionPane;
import clubmanagement.ui.member.reservation.MyReservationsPanel;
import clubmanagement.ui.member.voucher.PurchaseVouchersPanel;
import clubmanagement.ui.member.voucher.MyVouchersPanel;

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
                new MemberDataPanel(this),
                new RectificationNotificationsPanel(this)
        );
    }

    @Override
    public void notifySelection(Member member) {
        super.notifySelection(member);
        if (member == null || member.getId() == null) return;
        try {
            long unread = new RectificationService().findResolutions(member.getId()).stream()
                    .filter(resolution -> !resolution.read()).count();
            if (unread > 0) JOptionPane.showMessageDialog(getParentWindow(),
                    "Tienes " + unread + " notificaciones de solicitudes sin leer. Puedes consultarlas en Notificaciones.",
                    "Notificaciones", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(getParentWindow(), "No se han podido consultar las notificaciones.\n" + e.getMessage(),
                    "Error al consultar notificaciones", JOptionPane.ERROR_MESSAGE);
        }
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
