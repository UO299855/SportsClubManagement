package ips.clubmanagement.model.service.income.impl;

import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.income.IncomeService;
import ips.clubmanagement.model.service.income.impl.commands.FindInInterval;

import java.time.LocalDate;
import java.util.List;

public class IncomeServiceImpl implements IncomeService {

    @Override
    public List<ForeseenIncome> finInTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindInInterval(start, end));
    }
}
