package ips.clubmanagement.model.entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Receipt {

    private Integer id;
    private ReceiptStatus status;
    private Integer memberId;
    private LocalDate emissionDate;
    private LocalDate valueDate;
    private Double amount;
    private Integer claimCount = 0;
    private List<ReceiptCourse> courses = new ArrayList<>();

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

    public Integer getClaimCount() {
        return claimCount;
    }

    public void setClaimCount(Integer claimCount) {
        this.claimCount = claimCount == null ? 0 : claimCount;
    }

    public boolean isIncorriente() {
        return claimCount != null && claimCount > 0;
    }

    public List<ReceiptCourse> getCourses() {
        return courses;
    }

    public void setCourses(List<ReceiptCourse> courses) {
        this.courses = courses == null ? new ArrayList<>() : new ArrayList<>(courses);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Receipt receipt = (Receipt) o;
        return Objects.equals(memberId, receipt.memberId)
                && Objects.equals(valueDate, receipt.valueDate)
                && Objects.equals(claimCount, receipt.claimCount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, valueDate, claimCount);
    }

    @Override
    public String toString() {
        return "Receipt{" +
                "id=" + id +
                ", status=" + status +
                ", memberId=" + memberId +
                ", emissionDate=" + emissionDate +
                ", valueDate=" + valueDate +
                ", amount=" + amount +
                ", claimCount=" + claimCount +
                ", courses=" + courses.size() +
                '}';
    }
}
