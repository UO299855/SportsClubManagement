package ips.clubmanagement.db;

/**
 * For ordinary DB usage
 */
public class PersistenceException extends Exception{

    public PersistenceException(String cause){
        super(cause);
    }

    public PersistenceException(Throwable e) {
        super(e);
    }
}
