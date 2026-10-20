package ips.clubmanagement.db;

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
