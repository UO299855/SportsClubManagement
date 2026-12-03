package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.auditor.AuditorPanel;
import ips.clubmanagement.ui.contract.AbstractAppWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import java.util.List;

public class AuditorWindow extends AbstractAppWindow<Auditor> {

    private final static Auditor dummyAuditor = new Auditor("Auditor");
    private List<AbstractSectionPanel<Auditor>> screens;
    private JComboBox<Auditor> loginCombo;

    @Override
    protected List<AbstractSectionPanel<Auditor>> getSectionPanels() {
        if(this.screens != null) return screens;

        this.screens = List.of(
                new AuditorPanel(this)
        );
        return screens;
    }

    @Override
    protected JComboBox<Auditor> getLoginCombo() {
        if(this.loginCombo == null) {
            this.loginCombo = new JComboBox<>();
            ComboUtil.setComboBoxDisplay(loginCombo, Auditor::name);
        }
        return this.loginCombo;
    }

    @Override
    protected String screenToShowFromSelected(Auditor selected) {
        return AuditorPanel.SCREEN_NAME;
    }

    @Override
    protected List<Auditor> computeLoginComboValues() {
        return List.of(dummyAuditor);
    }
}
