package com.smartsales.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_review_media")
@Getter
@Setter
@NoArgsConstructor
public class ReviewMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;
    @Column(name = "media_type", nullable = false, length = 20)
    private String mediaType;
    @Column(name = "file_url", nullable = false, length = 1000)
    private String fileUrl;
    @Column(name = "file_name", length = 255)
    private String fileName;
    @Column(name = "file_size")
    private Long fileSize;
    @Column(name = "mime_type", length = 100)
    private String mimeType;
    @Column(name = "duration_seconds")
    private Integer durationSeconds;
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

}