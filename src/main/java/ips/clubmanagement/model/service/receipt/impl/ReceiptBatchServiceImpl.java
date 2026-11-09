package ips.clubmanagement.model.service.receipt.impl;

import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.commands.CreateReceiptBatch;
import ips.clubmanagement.model.service.receipt.commands.FindAllCourses;
import ips.clubmanagement.model.service.receipt.commands.FindAllMembers;
import ips.clubmanagement.model.service.receipt.commands.FindAllReceiptBatches;
import ips.clubmanagement.model.service.receipt.commands.FindPendingReceiptsForBatch;
import ips.clubmanagement.model.service.receipt.commands.FindReceiptBatchDetails;
import ips.clubmanagement.model.service.receipt.commands.SimulateBankResponse;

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
}
