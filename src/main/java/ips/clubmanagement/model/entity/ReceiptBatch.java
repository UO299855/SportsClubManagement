package ips.clubmanagement.model.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Agrupación de recibos pendientes de cobro que se envía al banco.
 * Se genera un fichero SEPA por cada socio incluido en el lote.
 */
public class ReceiptBatch {

    private Integer id;
    private LocalDateTime createdAt;
    private List<Receipt> receipts = new ArrayList<>();

    public ReceiptBatch() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<Receipt> getReceipts() {
        return receipts;
    }

    public void setReceipts(List<Receipt> receipts) {
        this.receipts = receipts == null ? new ArrayList<>() : new ArrayList<>(receipts);
    }

    public int getReceiptCount() {
        return receipts.size();
    }

    public double getTotalAmount() {
        return receipts.stream()
                .map(Receipt::getAmount)
                .filter(amount -> amount != null)
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    @Override
    public String toString() {
        return "ReceiptBatch{" +
                "id=" + id +
                ", createdAt=" + createdAt +
                ", receipts=" + receipts.size() +
                '}';
    }
}
