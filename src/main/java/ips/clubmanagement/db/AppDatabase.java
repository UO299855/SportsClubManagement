package ips.clubmanagement.db;

import org.apache.commons.dbutils.DbUtils;

import java.io.FileInputStream;
import java.io.IOException;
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

	// DB params read from config file
	private String driver;
	private String url;
	private static boolean databaseCreated=false;



	/**
	 * Crea una instancia, leyendo los parametros de driver y url de application.properties
	 */
	public AppDatabase() {
		Properties prop = new Properties();
		try (FileInputStream fs = new FileInputStream(DB_PROPERTIES)) {
			prop.load(fs);
		} catch (IOException e) {
			throw new AppDbException(e);
		}
		driver = prop.getProperty("datasource.driver");
		url = prop.getProperty("datasource.url");
		if (driver == null || url == null)
			throw new AppDbException("Configuracion de driver y/o url no encontrada en application.properties");
		DbUtils.loadDriver(driver);
	}

	public String getUrl() {
		return url;
	}

	/** 
	 * Creacion de una base de datos limpia a partir del script schema.sql en src/main/properties
	 * (si onlyOnce=true solo ejecutara el script la primera vez
	 */
	public void createDatabase(boolean onlyOnce) {
		// actua como singleton si onlyOnce=true: solo la primera vez que se instancia 
		// para mejorar rendimiento en pruebas
		if (!databaseCreated || !onlyOnce) {
			executeScript(SQL_RESET);
			databaseCreated = true; // NOSONAR
		}
	}

	/** 
	 * Carga de datos iniciales a partir del script data.sql en src/main/properties
	 * (si onlyOnce=true solo ejecutara el script la primera vez
	 */
	public void populateDatabase() {
		executeScript(SQL_POPULATE);
	}
	
}
