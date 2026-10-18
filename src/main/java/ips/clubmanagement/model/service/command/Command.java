package ips.clubmanagement.model.service.command;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;

public interface Command<T> {

    T execute(Connection conn) throws PersistenceException;
}
