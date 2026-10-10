package ips.clubmanagement.persistence.employee.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.persistence.employee.EmployeeGateway;

import java.util.List;

public class EmployeeGatewayImpl implements EmployeeGateway {

    private static final String EXISTS_ACTIVE =
            "select count(*) from employee "
                    + "where id = ? and is_active = true";

    private static final String FIND_LEAST_BUSY =
            "select e.id, count(i.id) as pending_count "
                    + "from employee e "
                    + "left join incident i "
                    + "on i.assignee_id = e.id "
                    + "and i.status in ('ASSIGNED', 'PENDING_REPLY') "
                    + "where e.is_active = true "
                    + "and e.role = 'EMPLOYEE' "
                    + "group by e.id "
                    + "order by pending_count asc, e.id asc "
                    + "limit 1";

    private final AppDatabase db = new AppDatabase();

    @Override
    public boolean existsActive(int employeeId) {

        List<Object[]> result =
                db.executeQueryArray(
                        EXISTS_ACTIVE,
                        employeeId
                );

        Number count =
                (Number) result.get(0)[0];

        return count.intValue() > 0;
    }

    @Override
    public int findLeastBusyEmployee() {

        List<Object[]> result =
                db.executeQueryArray(FIND_LEAST_BUSY);

        if (result.isEmpty()) {
            throw new IllegalStateException(
                    "There are no active employees available"
            );
        }

        return ((Number) result.get(0)[0]).intValue();
    }
}
