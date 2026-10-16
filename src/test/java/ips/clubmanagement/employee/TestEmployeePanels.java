package ips.clubmanagement.employee;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.ui.admin.employee.DeleteEmployeePanel;
import ips.clubmanagement.ui.admin.employee.ModificateEmployeePanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;
import ips.clubmanagement.ui.contract.ParentScreen;

import javax.swing.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Ejercita los botones y los servicios reales, sustituyendo solo los diálogos. */
class TestEmployeePanels {

    static void check(AppDatabase database) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkOnEventThread(database);
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private static void checkOnEventThread(AppDatabase database) throws Exception {
        Parent parent = new Parent();
        DeletePanel delete = new DeletePanel(parent);
        delete.onShow(null);
        JComboBox<Employee> employees = field(delete, DeleteEmployeePanel.class, "employeeComboBox");
        JButton deleteButton = field(delete, DeleteEmployeePanel.class, "deleteButton");
        assertEquals(4, employees.getItemCount());
        assertFalse(deleteButton.isEnabled());
        selectEmployee(employees, 2);
        assertTrue(deleteButton.isEnabled());
        delete.answer = JOptionPane.NO_OPTION;
        deleteButton.doClick();
        try (var conn = database.getConnection()) {
            assertTrue(Factories.persistence.createEmployeeGateway().findById(2, conn).orElseThrow().isActive());
        }
        assertEquals(0, parent.returns);
        delete.answer = JOptionPane.YES_OPTION;
        deleteButton.doClick();
        assertNull(delete.error);
        assertEquals(1, parent.returns);
        try (var conn = database.getConnection()) {
            assertFalse(Factories.persistence.createEmployeeGateway().findById(2, conn).orElseThrow().isActive());
            assertEquals(1, Factories.persistence.createScheduleGateway().findByEmployeeId(2, conn).size());
        }
        delete.onShow(null);
        assertEquals(3, employees.getItemCount());

        ModifyPanel modify = new ModifyPanel(parent);
        modify.onShow(null);
        employees = field(modify, ModificateEmployeePanel.class, "employeeComboBox");
        JComboBox<Schedule> schedules = field(modify, ModificateEmployeePanel.class, "scheduleComboBox");
        JButton save = field(modify, ModificateEmployeePanel.class, "saveButton");
        JTextField name = field(modify, ModificateEmployeePanel.class, "nameField");
        JTabbedPane tabs = field(modify, ModificateEmployeePanel.class, "tabs");
        assertEquals(5, employees.getItemCount());
        assertFalse(save.isEnabled());
        selectEmployee(employees, 1);
        assertEquals(2, schedules.getItemCount());
        assertTrue(save.isEnabled());
        Employee original = (Employee) employees.getSelectedItem();
        name.setText("Editado desde la UI");
        save.doClick();
        assertNull(modify.error);
        assertEquals(2, parent.returns);
        assertEquals("Original", original.getName());
        try (var conn = database.getConnection()) {
            assertEquals("Editado desde la UI", Factories.persistence.createEmployeeGateway()
                    .findById(1, conn).orElseThrow().name());
            assertEquals(LocalTime.of(9, 0), Factories.persistence.createScheduleGateway()
                    .findById(1, conn).orElseThrow().mondayStart());
        }

        modify.onShow(null);
        selectEmployee(employees, 1);
        assertEquals("Editado desde la UI", name.getText());
        tabs.setSelectedIndex(1);
        assertFalse(save.isEnabled());
        for (int i = 0; i < schedules.getItemCount(); i++) {
            if (schedules.getItemAt(i).getId() == 1) {
                schedules.setSelectedIndex(i);
                break;
            }
        }
        assertTrue(save.isEnabled());
        Schedule originalSchedule = (Schedule) schedules.getSelectedItem();
        Map<DayOfWeek, JComboBox<LocalTime>> times = field(modify, ModificateEmployeePanel.class, "startTimes");
        times.get(DayOfWeek.MONDAY).setSelectedItem(LocalTime.of(10, 0));
        save.doClick();
        assertNull(modify.error);
        assertEquals(3, parent.returns);
        assertEquals(LocalTime.of(9, 0), originalSchedule.getStartTime(DayOfWeek.MONDAY));
        try (var conn = database.getConnection()) {
            assertEquals(LocalTime.of(10, 0), Factories.persistence.createScheduleGateway()
                    .findById(1, conn).orElseThrow().mondayStart());
        }

        modify.onShow(null);
        selectEmployee(employees, 1);
        name.setText("");
        save.doClick();
        assertNotNull(modify.error);
        assertEquals(3, parent.returns);
        assertEquals("", name.getText());
        assertNotNull(employees.getSelectedItem());
        try (var conn = database.getConnection()) {
            assertEquals("Editado desde la UI", Factories.persistence.createEmployeeGateway()
                    .findById(1, conn).orElseThrow().name());
        }
        selectEmployee(employees, 2);
        assertEquals(1, schedules.getItemCount());
        assertEquals("Otro", name.getText());
    }

    private static void selectEmployee(JComboBox<Employee> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        fail("No se encontró el empleado " + id);
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object panel, Class<?> type, String name) throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(panel);
    }

    private static class Parent implements ParentScreen {
        int returns;
        public void backToParent() { returns++; }
        public void registerScreen(AbstractReturnScreen screen) { }
    }

    private static class DeletePanel extends DeleteEmployeePanel {
        int answer;
        String error;
        DeletePanel(ParentScreen parent) { super(parent); }
        protected int confirmDeletion(Employee employee) { return answer; }
        protected void showSuccess() { }
        protected void showError(String message) { error = message; }
    }

    private static class ModifyPanel extends ModificateEmployeePanel {
        String error;
        ModifyPanel(ParentScreen parent) { super(parent); }
        protected void showSuccess() { }
        protected void showError(String message) { error = message; }
    }
}
