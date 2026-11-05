package ips.clubmanagement.model.entity;

/**
 * Cursillo incluido en un recibo, con el importe individual que aporta al total.
 */
public class ReceiptCourse {

    private Integer id;
    private Integer receiptId;
    private Integer courseId;
    private String courseName;
    private Double amount;

    public ReceiptCourse() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(Integer receiptId) {
        this.receiptId = receiptId;
    }

    public Integer getCourseId() {
        return courseId;
    }

    public void setCourseId(Integer courseId) {
        this.courseId = courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }
}
