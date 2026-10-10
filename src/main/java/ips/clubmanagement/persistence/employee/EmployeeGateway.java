package ips.clubmanagement.persistence.employee;

public interface EmployeeGateway {
    boolean existsActive(int employeeId);

    int findLeastBusyEmployee();
}
