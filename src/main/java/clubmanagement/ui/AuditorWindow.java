package clubmanagement.ui;

import clubmanagement.model.entity.Auditor;
import clubmanagement.ui.auditor.AuditorPanel;
import clubmanagement.ui.contract.AbstractAppWindow;
import clubmanagement.ui.contract.AbstractSectionPanel;

import java.util.List;

public class AuditorWindow extends AbstractAppWindow<Auditor> {

    public AuditorWindow(Auditor auditor, Runnable onClose) {
        super(auditor, onClose);
    }

    public AuditorWindow(Runnable onClose) {
        this(new Auditor("Auditor"), onClose);
    }

    @Override
    protected List<AbstractSectionPanel<Auditor>> getSectionPanels() {
        return List.of(
                new AuditorPanel(this)
        );
    }

    @Override
    protected String initialScreenFor(Auditor auditor) {
        return AuditorPanel.SCREEN_NAME;
    }
}
