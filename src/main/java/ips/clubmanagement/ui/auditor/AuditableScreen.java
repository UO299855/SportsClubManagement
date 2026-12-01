package ips.clubmanagement.ui.auditor;

import javax.swing.*;
import java.time.LocalDate;

public interface AuditableScreen {
    void updateInfo(LocalDate start, LocalDate end);
    JPanel getCenterPanel();
    String getScreenTitle();
    String getResultsFolderName();
    Object getResults();
}
