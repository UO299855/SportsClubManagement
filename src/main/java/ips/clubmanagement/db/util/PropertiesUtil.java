package ips.clubmanagement.db.util;

import ips.clubmanagement.db.exception.AppDbSetupException;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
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

    public static String fillPlaceholders(Properties queries, String queryAlias, Collection<?> ids) {
        String baseQuery = queries.getProperty(queryAlias);
        String placeHolders = String.join(", ",Collections.nCopies(ids.size(), "?"));
        return String.format(baseQuery, placeHolders);
    }
}
