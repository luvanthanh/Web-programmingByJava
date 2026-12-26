package com.smartsales.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
@RestController
@RequestMapping("/api/upload")
public class FileUploadController {

    private final Path uploadDirectory = Paths.get("uploads");

    @PostMapping("/product-images")
    public ResponseEntity<?> uploadProductImages(
            @RequestParam("files")
            List<MultipartFile> files) {

        try {

            if (files == null || files.isEmpty()) {

                return ResponseEntity
                        .badRequest()
                        .body(Map.of(
                                "message",
                                "Vui lòng chọn ít nhất một ảnh."
                        ));
            }

            List<String> imageUrls = new ArrayList<>();

            Files.createDirectories(uploadDirectory);

            for (MultipartFile file : files) {

                if (file == null || file.isEmpty()) {

                    continue;
                }

                String contentType =
                        file.getContentType();

                if (
                        contentType == null ||
                                !contentType.startsWith("image/")
                ) {

                    return ResponseEntity
                            .badRequest()
                            .body(Map.of(
                                    "message",
                                    "Chỉ được phép tải lên file ảnh."
                            ));
                }

                if (
                        file.getSize()
                                > 5 * 1024 * 1024
                ) {

                    return ResponseEntity
                            .badRequest()
                            .body(Map.of(
                                    "message",
                                    "Mỗi ảnh không được vượt quá 5MB."
                            ));
                }

                String originalFilename =
                        file.getOriginalFilename();

                String extension = "";

                if (
                        originalFilename != null &&
                                originalFilename.contains(".")
                ) {

                    extension =
                            originalFilename.substring(
                                    originalFilename.lastIndexOf(".")
                            );
                }

                String newFileName =
                        UUID.randomUUID()
                                + extension;

                Path targetLocation =
                        uploadDirectory.resolve(
                                newFileName
                        );

                Files.copy(
                        file.getInputStream(),
                        targetLocation,
                        StandardCopyOption.REPLACE_EXISTING
                );

                imageUrls.add(
                        "/uploads/" + newFileName
                );
            }

            return ResponseEntity.ok(
                    Map.of(
                            "imageUrls",
                            imageUrls
                    )
            );

        } catch (IOException e) {

            e.printStackTrace();

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "Không thể tải ảnh lên."
                    ));
        }
    }

    @PostMapping("/product-image")
    public ResponseEntity<?> uploadProductImage(
            @RequestParam("file") MultipartFile file) {

        try {

            if (file == null || file.isEmpty()) {
                return ResponseEntity
                        .badRequest()
                        .body(Map.of(
                                "message",
                                "Vui lòng chọn ảnh."
                        ));
            }

            String contentType = file.getContentType();

            if (contentType == null ||
                    !contentType.startsWith("image/")) {

                return ResponseEntity
                        .badRequest()
                        .body(Map.of(
                                "message",
                                "Chỉ được phép tải lên file ảnh."
                        ));
            }

            if (file.getSize() > 5 * 1024 * 1024) {

                return ResponseEntity
                        .badRequest()
                        .body(Map.of(
                                "message",
                                "Ảnh không được vượt quá 5MB."
                        ));
            }

            Files.createDirectories(uploadDirectory);

            String originalFilename =
                    file.getOriginalFilename();

            String extension = "";

            if (originalFilename != null &&
                    originalFilename.contains(".")) {

                extension = originalFilename.substring(
                        originalFilename.lastIndexOf(".")
                );
            }

            String newFileName =
                    UUID.randomUUID() + extension;

            Path targetLocation =
                    uploadDirectory.resolve(newFileName);

            Files.copy(
                    file.getInputStream(),
                    targetLocation,
                    StandardCopyOption.REPLACE_EXISTING
            );

            String imageUrl =
                    "/uploads/" + newFileName;

            return ResponseEntity.ok(
                    Map.of(
                            "imageUrl",
                            imageUrl
                    )
            );

        } catch (IOException e) {

            e.printStackTrace();

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "Không thể tải ảnh lên."
                    ));
        }
    }
}