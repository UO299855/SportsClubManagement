package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;

public class ModificateEmployee {
    private final Employee employee;
    private final Schedule schedule;

    public ModificateEmployee(Employee employee, Schedule schedule) {
        this.employee = employee;
        this.schedule = schedule;
    }

    public void execute() {
    }
}
