package ips.clubmanagement.ui.auditor;

import ips.clubmanagement.util.JsonUtils;

import javax.swing.SwingWorker;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AuditSerializationWorker extends SwingWorker<Void, Void> {

    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final Object results;
    private final String folderName;

    public AuditSerializationWorker(Object results, String folderName) {
        this.results = results;
        this.folderName = folderName;
    }

    @Override
    protected Void doInBackground() throws IOException {
        Path folder = Path.of("auditing", folderName);
        Files.createDirectories(folder);
        JsonUtils.writeToFile(results, createTimestampedFile(folder).toFile());
        return null;
    }

    private Path createTimestampedFile(Path folder) throws IOException {
        String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP);
        int suffix = 0;

        while (true) {
            String filename = timestamp + (suffix == 0 ? "" : "_" + suffix) + ".json";
            Path file = folder.resolve(filename);
            try {
                Files.createFile(file);
                return file;
            } catch (FileAlreadyExistsException exception) {
                suffix++;
            }
        }
    }
}
