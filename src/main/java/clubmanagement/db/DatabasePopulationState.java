package clubmanagement.db;

import clubmanagement.db.exception.AppDbSetupException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Persists whether the application database already contains the demo data.
 *
 * <p>The value is stored in a small properties file next to the database so it
 * survives application restarts. The developer entry point and the normal
 * entry point update it whenever the database is reset or populated, keeping
 * both entry points consistent.</p>
 */
public final class DatabasePopulationState {

    private static final Path STATE_FILE = Path.of("database-state.properties");
    private static final String POPULATED_KEY = "database.populated";

    private DatabasePopulationState() {
    }

    public static boolean isPopulated() {
        if (!Files.exists(STATE_FILE)) {
            return false;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(STATE_FILE)) {
            properties.load(input);
            return Boolean.parseBoolean(properties.getProperty(POPULATED_KEY, "false"));
        } catch (IOException e) {
            throw new AppDbSetupException(e);
        }
    }

    public static void setPopulated(boolean populated) {
        Properties properties = new Properties();
        properties.setProperty(POPULATED_KEY, Boolean.toString(populated));
        try (OutputStream output = Files.newOutputStream(STATE_FILE)) {
            properties.store(output, "Estado de la base de datos de la aplicacion");
        } catch (IOException e) {
            throw new AppDbSetupException(e);
        }
    }
}
