package vn.edu.hcmute.uteshop;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

interface ImageStore {
    record StoredImage(String url, String key) {}

    StoredImage upload(byte[] bytes, String extension) throws IOException;
    void remove(String key) throws IOException;

    static byte[] read(MultipartFile file) {
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new ShopProblem("Ảnh tối đa 5 MB.");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new ShopProblem("Không đọc được tệp ảnh.");
        }
    }

    static String extension(byte[] file) {
        if (file.length >= 24 && (file[0] & 255) == 137 && file[1] == 80 && file[2] == 78
                && file[3] == 71 && file[4] == 13 && file[5] == 10 && file[6] == 26 && file[7] == 10) {
            return ".png";
        }
        if (file.length >= 4 && (file[0] & 255) == 255 && (file[1] & 255) == 216 && (file[2] & 255) == 255) {
            return ".jpg";
        }
        throw new ShopProblem("Chọn ảnh định dạng PNG hoặc JPG.");
    }
}
