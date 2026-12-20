package com.example.sd_24_striker_be.service.bill.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ReturnProofUploadService {
    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Path UPLOAD_DIRECTORY = Path.of("uploads", "returns").toAbsolutePath().normalize();

    public List<String> upload(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) throw new IllegalArgumentException("Chọn ít nhất một ảnh minh chứng");
        if (files.size() > 5) throw new IllegalArgumentException("Mỗi yêu cầu được tải tối đa 5 ảnh");
        List<String> urls = new ArrayList<>();
        try {
            Files.createDirectories(UPLOAD_DIRECTORY);
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) throw new IllegalArgumentException("Ảnh tải lên bị rỗng");
                if (file.getSize() > MAX_SIZE_BYTES) throw new IllegalArgumentException("Mỗi ảnh tối đa 5 MB");
                String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
                String extension = "image/png".equals(contentType) ? ".png" : "image/jpeg".equals(contentType) ? ".jpg" : null;
                if (extension == null) throw new IllegalArgumentException("Chỉ nhận ảnh PNG hoặc JPEG");
                byte[] content = file.getBytes();
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
                if (image == null) throw new IllegalArgumentException("Tệp tải lên không phải ảnh PNG/JPEG hợp lệ");
                String filename = UUID.randomUUID() + extension;
                Path destination = UPLOAD_DIRECTORY.resolve(filename).normalize();
                if (!destination.startsWith(UPLOAD_DIRECTORY)) throw new IllegalArgumentException("Đường dẫn ảnh không hợp lệ");
                Files.write(destination, content);
                urls.add("/uploads/returns/" + filename);
            }
            return urls;
        } catch (IOException e) {
            throw new IllegalArgumentException("Không thể lưu ảnh minh chứng", e);
        }
    }
}
