package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.DataDeletionService;
import ips.clubmanagement.ui.contract.AbstractAppWindow;

import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.member.MemberPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import java.util.Comparator;
import java.util.List;

public class ClubMemberWindow extends AbstractAppWindow<Member> {

    private final static MemberService memberService = Factories.service.createMemberService();

    private JComboBox<Member> memberCombo;


    @Override
    protected List<AbstractSectionPanel<Member>> getSectionPanels() {
        return List.of(
                new MemberPanel(this)
        );
    }

    @Override
    protected JComboBox<Member> getLoginCombo() {
        if(this.memberCombo != null) return this.memberCombo;
        this.memberCombo = new JComboBox<>();
        ComboUtil.setComboBoxDisplay(memberCombo, Member::getName);
        return memberCombo;
    }

    @Override
    protected String screenToShowFromSelected(Member selected) {
        if (new DataDeletionService().findAnonymizedMemberIds().contains(selected.getId())) {
            JOptionPane.showMessageDialog(this, "Esta cuenta ya no está disponible.", "Acceso denegado",
                    JOptionPane.ERROR_MESSAGE);
            return null;
        }
        return MemberPanel.SCREEN_NAME;
    }

    @Override
    protected List<Member> computeLoginComboValues() {
        List<Integer> anonymized = new DataDeletionService().findAnonymizedMemberIds();
        return memberService
                .findAll()
                .stream()
                .filter(member -> !anonymized.contains(member.getId()))
                .sorted(Comparator.comparing(Member::getName))
                .toList();
    }
}
