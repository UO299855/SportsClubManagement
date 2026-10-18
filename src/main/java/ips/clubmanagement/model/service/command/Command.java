package ips.clubmanagement.model.service.command;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.model.BusinessException;

import java.sql.Connection;

public interface Command<T> {

    T execute(Connection conn) throws PersistenceException, BusinessException;
}
