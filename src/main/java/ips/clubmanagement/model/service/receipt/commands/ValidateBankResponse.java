package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.Map;

/**
 * Comprueba que se puede simular la respuesta del banco de un lote sin generar
 * ningún fichero.
 */
public class ValidateBankResponse implements Command<Void> {

    private final int batchId;
    private final Map<Integer, ReturnReason> returns;

    public ValidateBankResponse(int batchId, Map<Integer, ReturnReason> returns) {
        this.batchId = batchId;
        this.returns = returns;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        BankResponseValidator.validate(conn, batchId, returns);
        return null;
    }
}
