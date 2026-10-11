package ips.clubmanagement.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class PropertiesUtil {

    public static Properties loadFromFile(String fileName) {
        Properties prop = new Properties();
        try (FileInputStream fs = new FileInputStream(fileName)) {
            prop.load(fs);
        } catch(IOException e) {
            throw new AppDbSetupException(e);
        }
        return prop;
    }
}
