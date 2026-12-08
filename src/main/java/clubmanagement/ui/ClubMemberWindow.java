package clubmanagement.ui;

import clubmanagement.model.entity.Member;
import clubmanagement.ui.contract.AbstractAppWindow;
import clubmanagement.ui.contract.AbstractSectionPanel;
import clubmanagement.ui.member.MemberPanel;

import java.util.List;

public class ClubMemberWindow extends AbstractAppWindow<Member> {

    public ClubMemberWindow(Member member, Runnable onClose) {
        super(member, onClose);
    }

    @Override
    protected List<AbstractSectionPanel<Member>> getSectionPanels() {
        return List.of(
                new MemberPanel(this)
        );
    }

    @Override
    protected String initialScreenFor(Member member) {
        return MemberPanel.SCREEN_NAME;
    }
}
