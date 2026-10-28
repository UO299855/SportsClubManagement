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
    private final String GEO_PATH = "/ui/member/map/";

    Map<String, String> fetchFacilityData() {
        var geoJsonfiles = geoJsonfiles();
        Map<String, String> map = new HashMap<>();
        for(var file : geoJsonfiles) {

            String fileName = file.getFileName().toString();
            fileName = fileName.split("\\.")[0];
            String read = leerArchivoGeoJson(String.format(
                    "%s/%S",
                    GEO_PATH,
                    file.getFileName()
            ));
            // TODO delete this
            System.out.println(fileName);
            //System.out.println(read);
            //System.out.println();

            map.put(fileName,
                    read);
        }
        return map;
    }

    /**
     * Utilidad para leer un archivo del classpath a String
     */
    private String leerArchivoGeoJson(String resourcePath) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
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

    private List<Path> geoJsonfiles() {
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
