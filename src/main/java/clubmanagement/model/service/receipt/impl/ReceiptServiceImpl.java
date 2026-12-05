package clubmanagement.model.service.receipt.impl;

import clubmanagement.model.entity.Receipt;
import clubmanagement.model.entity.ReceiptStatus;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.receipt.ReceiptService;
import clubmanagement.model.service.receipt.commands.FindAllCourses;
import clubmanagement.model.service.receipt.commands.FindAllMembers;
import clubmanagement.model.service.receipt.commands.FindPendingMonths;
import clubmanagement.model.service.receipt.commands.FindPendingReceipts;
import clubmanagement.model.service.receipt.commands.FindReceiptMonths;
import clubmanagement.model.service.receipt.commands.FindReceipts;
import clubmanagement.model.service.receipt.commands.FindReceiptsInTimeInterval;
import clubmanagement.model.service.receipt.commands.FindReturnedReceipts;
import clubmanagement.model.service.receipt.commands.GenerateAndIssueBatch;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class ReceiptServiceImpl implements ReceiptService {

    @Override
    public List<MemberOption> findAllMembers() {
        return CommandExecutor.execute(new FindAllMembers());
    }

    @Override
    public List<CourseOption> findAllCourses() {
        return CommandExecutor.execute(new FindAllCourses());
    }

    @Override
    public List<YearMonth> findPendingMonths() {
        return CommandExecutor.execute(new FindPendingMonths());
    }

    @Override
    public List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId) {
        return CommandExecutor.execute(new FindPendingReceipts(memberId, month, courseId));
    }

    @Override
    public List<ReturnedReceipt> findReturnedReceipts() {
        return CommandExecutor.execute(new FindReturnedReceipts());
    }

    @Override
    public GenerationResult generateAndIssueBatch(
            List<PendingReceiptKey> keys,
            boolean includeIncorrientes,
            Path exportDirectory) {
        return CommandExecutor.execute(
                new GenerateAndIssueBatch(keys, includeIncorrientes, exportDirectory));
    }

    @Override
    public List<YearMonth> findReceiptMonths() {
        return CommandExecutor.execute(new FindReceiptMonths());
    }

    @Override
    public List<ReceiptView> findReceipts(Integer memberId, YearMonth month, Integer courseId,
                                          ReceiptStatus status) {
        return CommandExecutor.execute(new FindReceipts(memberId, month, courseId, status));
    }

    @Override
    public List<Receipt> findInTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindReceiptsInTimeInterval(start, end));
    }
}
