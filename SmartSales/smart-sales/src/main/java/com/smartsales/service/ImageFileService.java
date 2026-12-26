
package com.smartsales.service;

import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class ImageFileService {

    private final Path uploadDirectory =
            Paths.get("uploads").toAbsolutePath().normalize();

    public void deleteImage(String imageUrl) {

        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return;
        }

        if (!imageUrl.startsWith("/uploads/")) {
            return;
        }

        try {

            String fileName =
                    imageUrl.substring("/uploads/".length());

            Path imagePath =
                    uploadDirectory
                            .resolve(fileName)
                            .normalize();

            if (!imagePath.startsWith(uploadDirectory)) {

                System.err.println(
                        "Không thể xóa file ngoài thư mục uploads: "
                                + imageUrl
                );

                return;
            }

            if (Files.exists(imagePath)) {

                Files.delete(imagePath);

                System.out.println(
                        "Đã xóa file ảnh: "
                                + imagePath
                );
            }

        } catch (IOException e) {

            System.err.println(
                    "Không thể xóa file ảnh: "
                            + imageUrl
            );

            e.printStackTrace();
        }
    }
}

