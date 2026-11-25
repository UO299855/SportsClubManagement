package ips.clubmanagement.model.service.income;

import ips.clubmanagement.model.entity.income.ForeseenIncome;

import java.time.LocalDate;
import java.util.List;

public interface IncomeService {
    List<ForeseenIncome> finInTimeInterval(LocalDate start, LocalDate end);
}
