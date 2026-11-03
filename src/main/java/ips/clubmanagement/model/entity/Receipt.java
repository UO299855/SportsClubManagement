package ips.clubmanagement.model.entity;

import java.time.LocalDate;
import java.util.Objects;

public class Receipt {

    private Integer id;
    private ReceiptStatus status;
    private Integer memberId;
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

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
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
        return Objects.equals(memberId, receipt.memberId) && Objects.equals(courseId, receipt.courseId) && Objects.equals(valueDate, receipt.valueDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, courseId, valueDate);
    }

    @Override
    public String toString() {
        return "Receipt{" +
                "id=" + id +
                ", status=" + status +
                ", memberId=" + memberId +
                ", courseId=" + courseId +
                ", emissionDate=" + emissionDate +
                ", valueDate=" + valueDate +
                ", amount=" + amount +
                '}';
    }
}
