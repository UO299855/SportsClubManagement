package ips.clubmanagement.db.exception;

/**
 * This exception is unchecked. Throw it only when executing setup or populating scripts
 * For ordinary database usage, throw PersistenceException
 */
public class AppDbSetupException extends RuntimeException{

    public AppDbSetupException(String cause){
        super(cause);
    }

    public AppDbSetupException(Throwable e) {
        super(e);
    }
}
