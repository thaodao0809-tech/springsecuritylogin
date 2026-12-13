package vn.edu.hcmute.uteshop;

import java.nio.file.Files;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!cloudinary")
class LocalMediaController {
    private final LocalImageStore images;

    LocalMediaController(LocalImageStore images) {
        this.images = images;
    }

    @GetMapping("/media/{key}")
    ResponseEntity<FileSystemResource> image(@PathVariable String key) {
        var file = images.path(key);
        if (!Files.isRegularFile(file)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(key.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file));
    }
}
