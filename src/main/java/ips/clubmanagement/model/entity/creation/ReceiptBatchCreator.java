package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchDto;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;

import java.util.List;

public class ReceiptBatchCreator {

    public static ReceiptBatch fromDto(ReceiptBatchDto dto) {
        return fromDto(dto, List.of());
    }

    public static ReceiptBatch fromDto(ReceiptBatchDto dto, List<Receipt> receipts) {
        if (dto == null) {
            throw new IllegalArgumentException();
        }

        ReceiptBatch batch = new ReceiptBatch();
        batch.setId(dto.id());
        batch.setCreatedAt(dto.createdAt());
        batch.setReceipts(receipts);
        return batch;
    }
}
