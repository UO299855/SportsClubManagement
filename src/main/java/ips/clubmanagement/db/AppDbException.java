package ips.clubmanagement.db;

public class AppDbException extends RuntimeException{

    public AppDbException(String cause){
        super(cause);
    }

    public AppDbException(Throwable e) {
        super(e);
    }
}
