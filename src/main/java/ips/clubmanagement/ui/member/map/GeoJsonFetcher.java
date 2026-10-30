package ips.clubmanagement.ui.member.map;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


class GeoJsonFetcher {
    private final static  String GEO_PATH = "/ui/member/map/facilities/";
    private static Map<String, String> facilities;

    private GeoJsonFetcher(){}

    static Map<String, String> fetchFacilityData() {
        if(facilities != null) return facilities;

        var geoJsonfiles = geoJsonfiles();
        facilities = new HashMap<>();
        for(var file : geoJsonfiles) {

            String fileName = file.getFileName().toString();
            fileName = fileName.split("\\.")[0];
            String read = radGeoJsonFile(String.format(
                    "%s/%S",
                    GEO_PATH,
                    file.getFileName()
            ));
            facilities.put(fileName,
                    read);
        }
        return facilities;
    }


    private static String radGeoJsonFile(String resourcePath) {
        try (InputStream is = GeoJsonFetcher.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                System.err.println("No se encontró el recurso GeoJSON: " + resourcePath);
                return null;
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("Error leyendo el archivo GeoJSON: " + e.getMessage());
            return null;
        }
    }

    private static List<Path> geoJsonfiles() {
        URL url = MapScreen.class.getResource(GEO_PATH);
        if(url == null) return List.of();
        try (Stream<Path> paths = Files.list(Path.of(url.toURI()))) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".geojson"))
                    .toList();
        } catch (IOException | URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }
}
