package ips.clubmanagement.ui.employee.course;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.ui.course.CoursesPanel;
import ips.clubmanagement.ui.employee.EmployeePanel;

public class TrainerCoursesPanel extends CoursesPanel<Employee> {

    public TrainerCoursesPanel(EmployeePanel parent) {
        super(parent, false);
    }

    @Override
    public String getScreenTitle() {
        return "Consultar cursillos";
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null && employee.getRole() == Role.TRAINER;
    }
}
