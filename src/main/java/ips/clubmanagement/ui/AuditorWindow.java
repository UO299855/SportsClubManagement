package ips.clubmanagement.ui;

import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.ui.auditor.AuditorPanel;
import ips.clubmanagement.ui.contract.AbstractAppWindow;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;

import javax.swing.*;
import java.util.List;

public class AuditorWindow extends AbstractAppWindow<Auditor> {

    private final Auditor dummyAuditor = new Auditor("Auditor");
    private List<AbstractSectionPanel<Auditor>> screens;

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
        return null;
    }

    @Override
    protected String screenToShowFromSelected(Auditor selected) {
        return AuditorPanel.SCREEN_NAME;
    }

    @Override
    protected List<Auditor> computeLoginComboValues() {
        return List.of(this.dummyAuditor);
    }
}
