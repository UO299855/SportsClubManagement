package ips.clubmanagement.model.entity;

import java.time.LocalDate;
import java.util.Objects;

public class Receipt {

    private Integer id;
    private ReceiptStatus status;
    private Integer clientId;
    private Integer courseId;
    private LocalDate emissionDate;
    private LocalDate valueDate;
    private Double amount;

    public Receipt() {

    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public ReceiptStatus getStatus() {
        return status;
    }

    public void setStatus(ReceiptStatus status) {
        this.status = status;
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public Integer getCourseId() {
        return courseId;
    }

    public void setCourseId(Integer courseId) {
        this.courseId = courseId;
    }

    public LocalDate getEmissionDate() {
        return emissionDate;
    }

    public void setEmissionDate(LocalDate emissionDate) {
        this.emissionDate = emissionDate;
    }

    public LocalDate getValueDate() {
        return valueDate;
    }

    public void setValueDate(LocalDate valueDate) {
        this.valueDate = valueDate;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Receipt receipt = (Receipt) o;
        return Objects.equals(clientId, receipt.clientId) && Objects.equals(courseId, receipt.courseId) && Objects.equals(valueDate, receipt.valueDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clientId, courseId, valueDate);
    }

    @Override
    public String toString() {
        return "Receipt{" +
                "id=" + id +
                ", status=" + status +
                ", clientId=" + clientId +
                ", courseId=" + courseId +
                ", emissionDate=" + emissionDate +
                ", valueDate=" + valueDate +
                ", amount=" + amount +
                '}';
    }
}
