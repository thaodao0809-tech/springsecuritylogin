package vn.edu.hcmute.uteshop;

import com.cloudinary.Cloudinary;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("cloudinary")
class CloudinaryImageStore implements ImageStore {
    private final Cloudinary cloudinary;

    CloudinaryImageStore(@Value("${CLOUDINARY_CLOUD_NAME}") String cloudName,
                         @Value("${CLOUDINARY_API_KEY}") String apiKey,
                         @Value("${CLOUDINARY_API_SECRET}") String apiSecret) {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new IllegalStateException("Điền CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY và CLOUDINARY_API_SECRET.");
        }
        cloudinary = new Cloudinary(Map.of("cloud_name", cloudName, "api_key", apiKey, "api_secret", apiSecret,
                "secure", true));
    }

    @Override
    public StoredImage upload(byte[] bytes, String extension) throws IOException {
        String publicId = "uteshop/" + UUID.randomUUID();
        Map<?, ?> result = cloudinary.uploader().upload(bytes,
                Map.of("resource_type", "image", "public_id", publicId, "overwrite", false));
        if (!(result.get("secure_url") instanceof String url) || !url.startsWith("https://")
                || !(result.get("public_id") instanceof String imageId)) {
            throw new IOException("Cloudinary did not return an image URL and public ID");
        }
        return new StoredImage(url, "cloudinary:" + imageId);
    }

    @Override
    public void remove(String key) throws IOException {
        if (key.startsWith("cloudinary:")) {
            cloudinary.uploader().destroy(key.substring("cloudinary:".length()),
                    Map.of("resource_type", "image", "invalidate", true));
        }
    }
}
