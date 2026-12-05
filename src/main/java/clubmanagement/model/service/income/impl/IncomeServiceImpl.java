package clubmanagement.model.service.income.impl;

import clubmanagement.model.entity.income.ForeseenIncome;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.income.IncomeService;
import clubmanagement.model.service.income.impl.commands.FindInInterval;

import java.time.LocalDate;
import java.util.List;

public class IncomeServiceImpl implements IncomeService {

    @Override
    public List<ForeseenIncome> finInTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindInInterval(start, end));
    }
}
