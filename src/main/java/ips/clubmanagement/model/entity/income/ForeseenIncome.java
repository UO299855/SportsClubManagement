package ips.clubmanagement.model.entity.income;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ForeseenIncome(
        int id,
        LocalDateTime createdAt,
        BigDecimal amount,
        IncomeType type,
        int entityId,
        List<MadeIncome> incomeMade
)
{}
