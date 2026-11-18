package ips.clubmanagement.model.service.receipt.impl;

import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.commands.*;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class ReceiptBatchServiceImpl implements ReceiptBatchService {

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
        return findPendingReceipts(null, null, null).stream()
                .map(receipt -> YearMonth.from(receipt.valueDate()))
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    @Override
    public List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId) {
        return CommandExecutor.execute(new FindPendingReceiptsForBatch(memberId, month, courseId));
    }

    @Override
    public BatchDetails createBatch(List<Integer> receiptIds) {
        return CommandExecutor.execute(new CreateReceiptBatch(receiptIds));
    }

    @Override
    public void validateBatch(List<Integer> receiptIds) {
        CommandExecutor.execute(new ValidateReceiptBatch(receiptIds));
    }

    @Override
    public BatchDetails createBatch(List<Integer> receiptIds, Path exportDirectory) {
        return CommandExecutor.execute(new CreateReceiptBatch(receiptIds, exportDirectory));
    }

    @Override
    public List<BatchSummary> findAllBatches() {
        return CommandExecutor.execute(new FindAllReceiptBatches());
    }

    @Override
    public BatchDetails findBatch(int batchId) {
        return CommandExecutor.execute(new FindReceiptBatchDetails(batchId));
    }

    @Override
    public BankResponseDetails simulateBankResponse(int batchId, Map<Integer, ReturnReason> returns) {
        return CommandExecutor.execute(new SimulateBankResponse(batchId, returns));
    }

    @Override
    public void validateBankResponse(int batchId, Map<Integer, ReturnReason> returns) {
        CommandExecutor.execute(new ValidateBankResponse(batchId, returns));
    }

    @Override
    public BankResponseDetails simulateBankResponse(
            int batchId,
            Map<Integer, ReturnReason> returns,
            Path exportDirectory) {
        return CommandExecutor.execute(new SimulateBankResponse(batchId, returns, exportDirectory));
    }

    @Override
    public List<ReceiptBatch> findInTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindReceiptBatchesInTimeInterval(start, end));
    }
}
