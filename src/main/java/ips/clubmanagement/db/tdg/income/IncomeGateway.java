package ips.clubmanagement.db.tdg.income;

import ips.clubmanagement.model.entity.income.ForeseenIncome;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IncomeGateway {

    public record ForeseenIncomeDto(
            int id,
            String type,
            int entityId,
            BigDecimal amount,
            LocalDateTime createdAt
    ) {}

    public record IncomeMadeDto(
            int id,
            int foreseenIncomeId,
            String description,
            BigDecimal madeIncome,
            LocalDateTime madeAt
    ){}

    List<ForeseenIncomeDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn);
    List<IncomeMadeDto> findMade(int foreseenId, Connection conn);
}
