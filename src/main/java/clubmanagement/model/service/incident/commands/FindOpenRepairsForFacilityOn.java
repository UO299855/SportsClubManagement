package clubmanagement.model.service.incident.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.incident.RepairOrderGateway.FacilityRepairDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public record FindOpenRepairsForFacilityOn(int facilityId, LocalDate date)
        implements Command<List<FacilityRepairDto>> {
    @Override
    public List<FacilityRepairDto> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createRepairOrderGateway()
                .findOpenForFacilityOn(facilityId, date, conn);
    }
}
