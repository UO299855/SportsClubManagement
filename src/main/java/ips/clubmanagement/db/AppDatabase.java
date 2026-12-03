package ips.clubmanagement.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import ips.clubmanagement.db.exception.AppDbSetupException;
import ips.clubmanagement.db.util.AppDbUtil;
import ips.clubmanagement.db.util.PropertiesUtil;
import org.apache.commons.dbutils.DbUtils;
import org.h2.tools.Console;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Encapsula los datos de acceso JDBC, lectura de la configuracion
 * y scripts de base de datos para creacion y carga.
 */
public class AppDatabase extends AppDbUtil {
	//Localizacion de ficheros de configuracion y carga de bases de datos
	private static final String DB_PROPERTIES = "src/main/resources/config/db.properties";
	private static final String SQL_RESET = "src/main/resources/sqlScripts/reset.sql";
	private static final String SQL_POPULATE = "src/main/resources/sqlScripts/populate.sql";
	private static final String SQL_TRIGGERS = "src/main/resources/sqlScripts/triggers.sql";

	// DB params read from config file
	private final static String DRIVER;
	private final static String URL;
	private static boolean databaseCreated=false;

	private static final HikariDataSource dataSource;

	static {
		Properties prop = PropertiesUtil.loadFromFile(DB_PROPERTIES);
		DRIVER = prop.getProperty("datasource.driver");
		URL = System.getProperty("ips.datasource.url", prop.getProperty("datasource.url"));
		if (DRIVER == null || URL == null)
			throw new AppDbSetupException("Configuracion de driver y/o url no encontrada en db.properties");
		DbUtils.loadDriver(DRIVER);


		HikariConfig config = new HikariConfig();
		config.setJdbcUrl(getURL());
		// Not needed in our case
		// config.setUsername("user");
		// config.setPassword("tu_password");
		config.setMaximumPoolSize(10);
		config.setMinimumIdle(2);
		config.setIdleTimeout(30000);
		config.setConnectionTimeout(3000);
		dataSource = new HikariDataSource(config);
	}

	public static String getURL() {
		return URL;
	}

	@Override
	public String getUrl() {
		return URL;
	}

	@Override
	public Connection getConnection() throws SQLException {
		Connection conn = dataSource.getConnection();
		conn.setAutoCommit(false);
		return conn;
	}

	/** 
	 * Creacion de una base de datos limpia a partir del script reset.sql en src/main/properties
	 * (si onlyOnce=true solo ejecutara el script la primera vez
	 */
	public void createDatabase(boolean onlyOnce) {
		// actua como singleton si onlyOnce=true: solo la primera vez que se instancia 
		// para mejorar rendimiento en pruebas
		if (!databaseCreated || !onlyOnce) {
			executeScript(SQL_RESET);
			executeScript(SQL_TRIGGERS);
			databaseCreated = true; // NOSONAR
		}
	}

	/** 
	 * Carga de datos iniciales a partir del script populate.sql
	 * (si onlyOnce=true solo ejecutara el script la primera vez
	 */
	public void populateDatabase() {
		executeScript(SQL_POPULATE);
	}

	public static void openSwingConsole() {
		Thread t = new Thread(() -> {
			try {
				Console.main("-url", getURL());
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}, "h2-console");
		t.setDaemon(true);
		t.start();
	}
	
}
