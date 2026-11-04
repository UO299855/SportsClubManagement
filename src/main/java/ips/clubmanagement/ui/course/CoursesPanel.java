package ips.clubmanagement.ui.course;

import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Dimension;

public abstract class CoursesPanel<T> extends AbstractReturnScreen<T> {

    private final boolean memberView;
    private JPanel centerPanel;

    protected CoursesPanel(ParentScreen<T> parent, boolean memberView) {
        super(parent, true);
        this.memberView = memberView;
        initCenterPanel();
    }

    @Override
    protected JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        centerPanel.add(new JLabel(
                "Vista preliminar: la consulta de datos y las acciones aún no están disponibles."
        ), BorderLayout.NORTH);

        JPanel lists = new JPanel(new GridLayout(1, 2, 25, 0));
        if (memberView) {
            lists.add(createAvailableCoursesPanel());
            lists.add(createEnrolledCoursesPanel());
        } else {
            lists.add(createAssignedCoursesPanel());
            lists.add(createStudentsPanel());
        }
        centerPanel.add(lists, BorderLayout.CENTER);
        return centerPanel;
    }

    private JPanel createAvailableCoursesPanel() {
        JPanel panel = createListPanel("Cursillos disponibles y en curso");
        panel.add(createCourseTable("Estado"), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(createDisabledButton("Solicitar inscripción"));
        actions.add(createDisabledButton("Solicitar lista de espera"));
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createEnrolledCoursesPanel() {
        JPanel panel = createListPanel("Mis cursillos inscritos");
        panel.add(createCourseTable("Estado de inscripción"), BorderLayout.CENTER);

        JPanel waitingList = createListPanel("Mi lista de espera");
        JScrollPane waitingTable = createTable(new String[]{
                "Cursillo", "Fecha de solicitud", "Posición", "Estado de solicitud"
        });
        waitingTable.setPreferredSize(new Dimension(0, 100));
        waitingList.add(waitingTable, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(5, 10));
        bottom.add(waitingList, BorderLayout.CENTER);
        bottom.add(new JLabel("La inscripción confirmada aparecerá en Mis cursillos inscritos."),
                BorderLayout.SOUTH);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createAssignedCoursesPanel() {
        JPanel panel = createListPanel("Cursillos asignados");
        panel.add(createCourseTable("Estado"), BorderLayout.CENTER);
        panel.add(new JLabel("Selecciona un cursillo para consultar sus alumnos inscritos."),
                BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createStudentsPanel() {
        JPanel panel = createListPanel("Alumnos inscritos");
        panel.add(createTable(new String[]{
                "N.º de socio", "Nombre", "Apellidos"
        }), BorderLayout.CENTER);
        panel.add(new JLabel("Cursillo seleccionado: —"), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createListPanel(String title) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        return panel;
    }

    private JScrollPane createCourseTable(String statusColumn) {
        return createTable(new String[]{
                "Cursillo", "Horario", "Instalación", "Plazas libres",
                "Entrenador", "Inicio", "Fin", "Días", "Descripción", statusColumn
        });
    }

    private JScrollPane createTable(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(140);
        }
        return new JScrollPane(table);
    }

    private JButton createDisabledButton(String text) {
        JButton button = new JButton(text);
        button.setEnabled(false);
        return button;
    }
}
