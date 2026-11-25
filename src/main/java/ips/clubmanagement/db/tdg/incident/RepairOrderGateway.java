package ips.clubmanagement.db.tdg.incident;

import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;

public interface RepairOrderGateway {
    int add(int incidentId, int employeeId, BigDecimal estimatedPersonHours, Connection conn)
            throws PersistenceException;

    boolean hasActiveForFacility(int facilityId, Connection conn) throws PersistenceException;
}
