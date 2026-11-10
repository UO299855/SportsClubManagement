package ips.clubmanagement.db.util;

import ips.clubmanagement.db.exception.AppDbSetupException;
import ips.clubmanagement.db.exception.PersistenceException;
import org.apache.commons.dbutils.DbUtils;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.ResultSetHandler;
import org.apache.commons.dbutils.handlers.*;

import java.io.FileReader;
import java.io.Reader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.jdbc.ScriptRunner;

/**
 * Metodos de utilidad para simplificar las queries realizadas en las clases 
 * que implementan la logica de negocio:
 * Se implementa como una clase abstracta para que la clase derivada implemente los detalles
 * relativos a la conexion y a la estructura de la base de datos a crear, y a la vez
 * pueda usar los metodos que se definen aqui.
 * 
 * <br>La mayoria de los metodos de utilidad utilizan apache commons-dbutils que gestiona todo el manejo
 * de resultsets, su mapeo a objetos y las excepciones permitiendo un codigo mucho mas limpio 
 * en las clases de la capa de negocio y DAOs.
 */
public abstract class AppDbUtil {
	/** Obtencion de la url de conexion que debe implementarse en la subclase */
	public abstract String getUrl();


	/** Obtiene un objeto conexion para esta base de datos */
	public abstract Connection getConnection() throws SQLException;

	//Documentacion de apache dbutils:
	//https://commons.apache.org/proper/commons-dbutils/apidocs/index.html
	//https://commons.apache.org/proper/commons-dbutils/examples.html
	
	/**
	 * Ejecuta una query sql con los parametros especificados mapeando el resultet en una lista de objetos 
	 * de la clase indicada en pojoClass;
	 * Utiliza apache commons-dbutils para realizar el mapeo y el manejo del resto de aspectos de jdbc
	 */
	public static <T> List<T> executeQueryPojo(Class<T> pojoClass, String sql, Connection conn, Object... params) throws PersistenceException {
		try {
			ResultSetHandler<List<T>> handler = pojoClass.isRecord()
					? new RecordListHandler<>(pojoClass)
					: new BeanListHandler<>(pojoClass);
			QueryRunner runner = new QueryRunner();
			return runner.query(conn, sql, handler, params);
		} catch (SQLException e) {
			throw new PersistenceException(e);
		}
	}

	/**
	 * Ejecuta una query sql con los parametros especificados mapeando el resultet en una lista de arrays de objetos;
	 * Utiliza apache commons-dbutils para relizar el mapeo y el manejo del resto de aspectos de jdbc
	 */
	public List<Object[]> executeQueryArray(String sql, Object... params) throws PersistenceException {
		Connection conn = null;
		try {
			conn = this.getConnection();
			// Como no hay una clase especificada para realizar el mapeo, utiliza el ArrayListHandler
			ArrayListHandler beanListHandler = new ArrayListHandler();
			QueryRunner runner = new QueryRunner();
			return runner.query(conn, sql, beanListHandler, params);
		} catch (SQLException e) {
			throw new PersistenceException(e);
		} finally {
			DbUtils.closeQuietly(conn);
		}
	}

	/**
	 * Ejecuta una query sql devuelviendo los valores de la primera columna como una lista del tipo indicado.
	 */
	public static <T> List<T> executeQuerySingleColumn(String sql, Connection conn, Object... params) throws PersistenceException {
		try {
			QueryRunner runner = new QueryRunner();
			return runner.query(conn, sql, new ColumnListHandler<T>(), params);
		} catch (SQLException e) {
			throw new PersistenceException(e);
		}
	}

	public List<Map<String, Object>> executeQueryMap(String sql, Object... params) throws PersistenceException {
		Connection conn = null;
		try {
			conn = this.getConnection();
			MapListHandler beanListHandler = new MapListHandler();
			QueryRunner runner = new QueryRunner();
			return runner.query(conn, sql, beanListHandler, params);
		} catch (SQLException e) {
			throw new PersistenceException(e);
		} finally {
			DbUtils.closeQuietly(conn);
		}
	}

	public static int executeInsert(String sql, Connection conn, Object... params) throws PersistenceException {
		try {
			QueryRunner runner = new QueryRunner();
			// ScalarHandler<Number> extrae el id generado devuelto por el driver JDBC
			Number generatedId = runner.insert(conn, sql, new ScalarHandler<Number>(), params);
			if (generatedId == null) {
				throw new PersistenceException("No se pudo obtener el ID autogenerado para el registro.");
			}
			return generatedId.intValue();
		} catch (SQLException e) {
			throw new PersistenceException(e);
		}
	}

	/**
	 * Ejecuta una sentencia sql de actualizacion con los parametros especificados;
	 * Utiliza apache commons-dbutils para manejar todos los aspectos de jdbc
	 */
	public static int executeUpdate(String sql,Connection conn, Object... params) throws PersistenceException {
		try {
			QueryRunner runner = new QueryRunner();
			return runner.update(conn, sql, params);
		} catch (SQLException e) {
			throw new PersistenceException(e);
		}
	}
	
	/**
	 * Metodo simple para ejecutar todas las sentencias sql que se encuentran en un archivo, teniendo en cuenta:
	 * <br/>- Cada sentencia DEBE finalizar en ; pudiendo ocupar varias lineas
	 * <br/>- Se permiten comentarios de linea (--)
	 * <br/>- Todas las sentencias drop se ejecutan al principio, 
	 * y se ignoran los fallos en caso de que no exista la tabla (solo para drop)
	 */
	public void executeScript(String fileName) {
		try (Connection conn = this.getConnection();
		 	Reader reader = new FileReader(fileName)) {
			// ScriptRunner automatically handles comments...
			ScriptRunner runner = new ScriptRunner(conn);
			runner.setStopOnError(true);
			// Silent output, not verbose
			runner.setLogWriter(null);

			runner.runScript(reader);

		} catch (Exception e) {
			throw new AppDbSetupException(e);
		}
	}

	/**
	 * Ejecuta un conjunto de sentencias sql de actualizacion en un unico batch
	 */
	public void executeBatch(String[] sqls) throws PersistenceException {
		executeBatch(Arrays.asList(sqls));
	}
	
	/**
	 * Ejecuta un conjunto de sentencias sql de actualizacion en un unico batch
	 */
	public void executeBatch(List<String> sqls) throws PersistenceException {
		try (Connection cn = DriverManager.getConnection(getUrl()); Statement stmt = cn.createStatement()) {
			for (String sql : sqls)
				stmt.addBatch(sql);
			stmt.executeBatch();
		} catch (SQLException e) {
			// Importante:  no dejar pasar las excepciones 
			// (no limitarse a dejar el codigo autogenerado por Eclipse con printStackTrace)
			throw new PersistenceException(e);
		}
	}

	/**
	 * Ejecuta un conjunto de sentencias sql de actualizacion en un unico batch, 
	 * sin causar excepcion cuando falla la ejecucion
	 * (usado normalmente para borrar tablas de la bd, que fallarian si no existen)
	 */
	public void executeBatchNoFail(List<String> sqls) {
		try (Connection cn = DriverManager.getConnection(getUrl()); Statement stmt = cn.createStatement()) {
			for (String sql : sqls)
				executeWithoutException(stmt, sql);
		} catch (SQLException e) {
			throw new AppDbSetupException(e);
		}
	}

	private void executeWithoutException(Statement stmt, String sql) {
		try {
			stmt.executeUpdate(sql);
		} catch (SQLException e) {
			// no causa excepcion intencionaamente
		}
	}

}
