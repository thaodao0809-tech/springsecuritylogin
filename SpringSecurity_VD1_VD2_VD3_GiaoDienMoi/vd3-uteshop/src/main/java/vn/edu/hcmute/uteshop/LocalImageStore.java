package vn.edu.hcmute.uteshop;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!cloudinary")
class LocalImageStore implements ImageStore {
    private final Path directory;

    LocalImageStore(@Value("${app.images.directory}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    @Override
    public StoredImage upload(byte[] bytes, String extension) throws IOException {
        Files.createDirectories(directory);
        String key = UUID.randomUUID() + extension;
        Path target = path(key);
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            Files.deleteIfExists(target);
            throw e;
        }
        return new StoredImage("/media/" + key, "local:" + key);
    }

    @Override
    public void remove(String key) throws IOException {
        if (key.startsWith("local:")) {
            Files.deleteIfExists(path(key.substring(6)));
        }
    }

    Path path(String key) {
        if (!key.matches("[0-9a-f-]{36}[.](png|jpg)")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return directory.resolve(key);
    }
}
