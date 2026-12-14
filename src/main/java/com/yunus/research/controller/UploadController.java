package com.yunus.research.controller;

import com.cloudinary.Cloudinary;
import com.yunus.research.service.CloudinaryService;
import com.yunus.research.service.MemberService;
import com.yunus.research.dto.MemberDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
@Slf4j
public class UploadController {

    private final CloudinaryService cloudinaryService;
    private final MemberService memberService;
    private final Cloudinary cloudinary;

    /**
     * Test endpoint to verify Cloudinary configuration
     */
    @GetMapping("/test-cloudinary")
    public ResponseEntity<Map<String, Object>> testCloudinary() {
        try {
            String cloudName = cloudinary.config.cloudName;
            log.info("Cloudinary cloud name: {}", cloudName);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "cloudName", cloudName != null ? cloudName : "NOT SET",
                    "message", "Cloudinary is configured"));
        } catch (Exception e) {
            log.error("Cloudinary test failed", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage()));
        }
    }

    /**
     * Upload a news image to Cloudinary
     *
     * @param file The image file to upload
     * @return The URL of the uploaded image
     */
    @PostMapping("/news-image")
    public ResponseEntity<Map<String, Object>> uploadNewsImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File must be an image"));
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 5MB"));
        }

        try {
            String imageUrl = cloudinaryService.uploadNewsImage(file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "imageUrl", imageUrl,
                    "message", "Image uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload news image: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }

    /**
     * Upload a hero image to Cloudinary
     *
     * @param file The image file to upload
     * @return The URL of the uploaded image
     */
    @PostMapping("/hero-image")
    public ResponseEntity<Map<String, Object>> uploadHeroImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File must be an image"));
        }

        if (file.getSize() > 2 * 1024 * 1024) { // max 2MB
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 2MB"));
        }

        try {
            String imageUrl = cloudinaryService.uploadHeroImage(file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "imageUrl", imageUrl,
                    "message", "Hero image uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload hero image: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }

    /**
     * Upload a notice file (image, PDF, document) to Cloudinary
     *
     * @param file The file to upload
     * @return The URL of the uploaded file
     */
    @PostMapping("/notice-file")
    public ResponseEntity<Map<String, Object>> uploadNoticeFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        if (file.getSize() > 10 * 1024 * 1024) { // max 10MB
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 10MB"));
        }

        try {
            String fileUrl = cloudinaryService.uploadNoticeFile(file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "fileUrl", fileUrl,
                    "message", "Notice file uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload notice file: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }

    /**
     * Upload an instrument image to Cloudinary
     *
     * @param file The image file to upload
     * @return The URL of the uploaded image
     */
    @PostMapping("/instrument-image")
    public ResponseEntity<Map<String, Object>> uploadInstrumentImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File must be an image"));
        }

        if (file.getSize() > 4 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 4MB"));
        }

        try {
            log.info("Uploading instrument image: {}, size: {} bytes",
                    file.getOriginalFilename(), file.getSize());

            String imageUrl = cloudinaryService.uploadInstrumentImage(file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "imageUrl", imageUrl,
                    "message", "Instrument image uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload instrument image: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }

    /**
     * Upload an instrument document (SOP or Operating Procedure) to Cloudinary
     *
     * @param file The document file to upload
     * @return The URL of the uploaded document
     */
    @PostMapping("/instrument-document")
    public ResponseEntity<Map<String, Object>> uploadInstrumentDocument(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        if (file.getSize() > 10 * 1024 * 1024) { // max 10MB
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 10MB"));
        }

        try {
            log.info("Uploading instrument document: {}, size: {} bytes",
                    file.getOriginalFilename(), file.getSize());

            String fileUrl = cloudinaryService.uploadInstrumentDocument(file);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "fileUrl", fileUrl,
                    "data", Map.of("fileUrl", fileUrl),
                    "message", "Instrument document uploaded successfully"));
        } catch (Exception e) {
            log.error("Failed to upload instrument document: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }

    /**
     * Upload a member's profile photo to Cloudinary
     *
     * @param file     The image file to upload
     * @param username The member's username
     * @return The URL of the uploaded image
     */
    @PostMapping("/member-photo/{username}")
    public ResponseEntity<Map<String, Object>> uploadMemberPhoto(
            @RequestParam("file") MultipartFile file,
            @PathVariable String username) {

        // Validate file
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "No file provided"));
        }

        // Validate file type
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File must be an image"));
        }

        // Validate file size (max 5MB)
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", "File size must be less than 5MB"));
        }

        try {
            log.info("Received upload request for member: {}, file: {}, size: {} bytes",
                    username, file.getOriginalFilename(), file.getSize());

            // Upload to Cloudinary
            String photoUrl = cloudinaryService.uploadMemberPhoto(file, username);

            // Update member's photoUrl in database
            MemberDto updateDto = new MemberDto();
            updateDto.setPhotoUrl(photoUrl);

            var updatedMember = memberService.updateMemberProfile(username, updateDto);

            if (updatedMember.isPresent()) {
                log.info("Photo uploaded successfully for member: {}", username);
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "photoUrl", photoUrl,
                        "message", "Photo uploaded successfully"));
            } else {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "error", "Member not found"));
                }
        } catch (Exception e) {
            log.error("Failed to upload photo for member: {} - Error: {}", username, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage(),
                    "message", e.getMessage()));
        }
    }

    /**
     * Proxy a Cloudinary document (e.g. PDF) with inline disposition so browser
     * PDF viewers work even when Cloudinary blocks direct public PDF delivery (HTTP 401).
     */
    @GetMapping("/proxy")
    public ResponseEntity<byte[]> proxyCloudinaryFile(@RequestParam("url") String url) {
        try {
            CloudinaryService.ProxiedFile file = cloudinaryService.fetchCloudinaryFile(url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(file.contentType()));
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(file.filename(), StandardCharsets.UTF_8)
                    .build());
            headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
            return ResponseEntity.ok().headers(headers).body(file.bytes());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid proxy request for URL {}: {}", url, e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Failed to proxy Cloudinary file {}: {}", url, e.getMessage(), e);
            return ResponseEntity.status(502).build();
        }
    }
}
