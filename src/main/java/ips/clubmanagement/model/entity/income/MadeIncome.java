package ips.clubmanagement.model.entity.income;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MadeIncome (
        int id,
        String description,
        BigDecimal madeIncome,
        LocalDateTime madeAt
)
{}