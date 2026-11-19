package ips.clubmanagement.model.service.receipt.impl;

import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.commands.FindAllReceiptBatches;
import ips.clubmanagement.model.service.receipt.commands.FindReceiptBatchDetails;
import ips.clubmanagement.model.service.receipt.commands.FindReceiptBatchesInTimeInterval;
import ips.clubmanagement.model.service.receipt.commands.SimulateBankResponse;
import ips.clubmanagement.model.service.receipt.commands.ValidateBankResponse;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class ReceiptBatchServiceImpl implements ReceiptBatchService {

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
