package ips.clubmanagement.db.exception;

/**
 * For ordinary DB usage
 */
public class PersistenceException extends RuntimeException{

    public PersistenceException(String cause){
        super(cause);
    }

    public PersistenceException(Throwable e) {
        super(e);
    }
}
