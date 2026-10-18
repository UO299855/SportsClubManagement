package ips.clubmanagement.model.service.leave_request;

public class CreateLeaveRequestResult {

    private final int requestId;
    private final String status;

    public CreateLeaveRequestResult(int requestId, String status) {
        this.requestId = requestId;
        this.status = status;
    }

    public int getRequestId() {
        return requestId;
    }

    public String getStatus() {
        return status;
    }
}