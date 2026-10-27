package ips.clubmanagement.ui.admin.course;

import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ManageCoursesPanel extends AbstractReturnScreen {

    public static final String SCREEN_NAME = "Gestionar cursillos";

    private JPanel centerPanel;
    private final JComboBox<String> courseComboBox = new JComboBox<>(new String[]{"Nuevo cursillo"});
    private final JTextField scheduleField = new JTextField(25);
    private final JTextField placesField = new JTextField(25);
    private final JComboBox<String> trainerComboBox = new JComboBox<>();
    private final JComboBox<String> facilityComboBox = new JComboBox<>();
    private final JList<String> waitingList = new JList<>();
    private final JButton saveButton = new JButton("Guardar cambios");

    public ManageCoursesPanel(ParentScreen parent) {
        super(parent);
        initializePanel();
    }

    private void initializePanel() {
        JPanel panel = getCenterPanel();
        panel.setLayout(new BorderLayout(0, 20));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setPreferredSize(new Dimension(620, 500));

        JPanel selector = new JPanel(new BorderLayout(0, 8));
        selector.add(new JLabel("Cursillo:"), BorderLayout.NORTH);
        courseComboBox.setPreferredSize(new Dimension(320, 28));
        JPanel comboPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        comboPanel.add(courseComboBox);
        selector.add(comboPanel, BorderLayout.CENTER);
        content.add(selector, BorderLayout.NORTH);

        JPanel details = new JPanel(new GridLayout(0, 2, 10, 10));
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Datos del cursillo"),
                new EmptyBorder(10, 10, 10, 10)));
        scheduleField.setEditable(false);
        placesField.setEditable(false);
        addDetail(details, "Días de la semana:", createDaysOfWeekPanel());
        addDetail(details, "Horario:", scheduleField);
        addDetail(details, "Número de plazas:", placesField);
        addDetail(details, "Entrenador:", trainerComboBox);
        addDetail(details, "Instalación:", facilityComboBox);

        JPanel information = new JPanel(new BorderLayout(0, 20));
        information.add(details, BorderLayout.NORTH);
        information.add(createWaitingListPanel(), BorderLayout.CENTER);
        content.add(information, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrapper.add(content);
        panel.add(wrapper, BorderLayout.NORTH);
    }

    private JPanel createDaysOfWeekPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 3, 5, 5));
        for (String day : new String[]{"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"}) {
            panel.add(new JCheckBox(day));
        }
        return panel;
    }

    private JPanel createWaitingListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.add(new JLabel("Lista de espera:"), BorderLayout.WEST);
        saveButton.setEnabled(false);
        header.add(saveButton, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);

        waitingList.setVisibleRowCount(5);
        waitingList.setEnabled(false);
        panel.add(new JScrollPane(waitingList), BorderLayout.CENTER);
        return panel;
    }

    private void addDetail(JPanel panel, String label, JComponent field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    @Override
    protected JPanel getCenterPanel() {
        if (centerPanel == null) {
            centerPanel = new JPanel();
        }
        return centerPanel;
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }
}
