package ips.clubmanagement.model.service.income.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.income.IncomeGateway;
import ips.clubmanagement.db.tdg.income.IncomeGateway.*;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.entity.income.IncomeType;
import ips.clubmanagement.model.entity.income.MadeIncome;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindInInterval implements Command<List<ForeseenIncome>> {

    private final IncomeGateway incomeGateway = Factories.persistence.createIncomeGateway();

    private final LocalDate start;
    private final LocalDate end;

    public FindInInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<ForeseenIncome> execute(Connection conn) throws PersistenceException, BusinessException {
        return this.incomeGateway
                .findInTimeInterval(start, end, conn)
                .stream()
                .map(dto -> this.fromDto(dto, conn))
                .toList();
    }

    private ForeseenIncome fromDto(ForeseenIncomeDto dto, Connection conn) {
        var incomeMade = this.incomeGateway.findMade(dto.id(), conn)
                .stream()
                .map(this::fromMadeDto)
                .toList();

        return new ForeseenIncome(
            dto.id(),
            dto.createdAt(),
            dto.amount(),
            IncomeType.valueOf(dto.type()),
            dto.entityId(),
            incomeMade
        );
    }

    private MadeIncome fromMadeDto(IncomeMadeDto dto) {
        return new MadeIncome(
          dto.id(),
          dto.description(),
          dto.madeIncome(),
          dto.madeAt()
        );
    }


}
