package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

/**
 * Comprueba que los recibos seleccionados pueden agruparse en un lote de cobro
 * sin generar ningún fichero.
 */
public class ValidateReceiptBatch implements Command<Void> {

    private final List<Integer> receiptIds;

    public ValidateReceiptBatch(List<Integer> receiptIds) {
        this.receiptIds = receiptIds;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        ReceiptBatchValidator.validate(conn, receiptIds);
        return null;
    }
}
