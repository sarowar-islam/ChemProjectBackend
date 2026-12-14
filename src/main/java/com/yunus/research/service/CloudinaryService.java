package com.yunus.research.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryService {

    private final Cloudinary cloudinary;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public record ProxiedFile(byte[] bytes, String contentType, String filename) {
    }

    /**
     * Upload an image or file to Cloudinary with auto resource type
     *
     * @param file     The file to upload
     * @param folder   The folder in Cloudinary to store the file
     * @param publicId Optional custom public ID for the file
     * @return The secure URL of the uploaded file
     */
    public String uploadImage(MultipartFile file, String folder, String publicId) throws IOException {
        return uploadFile(file, folder, publicId, "auto");
    }

    /**
     * Upload a file to Cloudinary with explicit resource type
     */
    public String uploadFile(MultipartFile file, String folder, String publicId, String resourceType) throws IOException {
        try {
            log.info("Starting upload to Cloudinary. Folder: {}, PublicId: {}, ResourceType: {}, FileSize: {} bytes",
                    folder, publicId, resourceType, file.getSize());

            Map<String, Object> options = ObjectUtils.asMap(
                    "folder", folder,
                    "resource_type", resourceType,
                    "overwrite", true);

            if (publicId != null && !publicId.isEmpty()) {
                options.put("public_id", publicId);
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> uploadResult = cloudinary.uploader().upload(file.getBytes(), options);

            log.info("Cloudinary upload result: {}", uploadResult);

            String secureUrl = (String) uploadResult.get("secure_url");
            log.info("File uploaded successfully to Cloudinary: {}", secureUrl);

            return secureUrl;
        } catch (Exception e) {
            log.error("Failed to upload file to Cloudinary: {}", e.getMessage(), e);
            String message = e.getMessage();
            if (message != null && message.contains("cloud_name is disabled")) {
                message = "Cloudinary account/cloud_name is disabled or suspended. Please verify your CLOUDINARY_CLOUD_NAME and credentials in .env";
            }
            throw new IOException("Failed to upload file: " + message, e);
        }
    }

    /**
     * Upload a member profile photo
     *
     * @param file     The photo file
     * @param username The member's username (used as public ID)
     * @return The secure URL of the uploaded photo
     */
    public String uploadMemberPhoto(MultipartFile file, String username) throws IOException {
        return uploadImage(file, "research-group/members", username);
    }

    /**
     * Upload a news image to Cloudinary
     *
     * @param file The image file
     * @return The secure URL of the uploaded image
     */
    public String uploadNewsImage(MultipartFile file) throws IOException {
        String publicId = "news-" + UUID.randomUUID();
        return uploadImage(file, "research-group/news", publicId);
    }

    /**
     * Upload a hero image to Cloudinary
     *
     * @param file The image file
     * @return The secure URL of the uploaded image
     */
    public String uploadHeroImage(MultipartFile file) throws IOException {
        String publicId = "hero-" + UUID.randomUUID();
        return uploadImage(file, "research-group/hero", publicId);
    }

    /**
     * Upload an instrument image to Cloudinary
     *
     * @param file The image file
     * @return The secure URL of the uploaded image
     */
    public String uploadInstrumentImage(MultipartFile file) throws IOException {
        String publicId = "instrument-" + UUID.randomUUID();
        return uploadImage(file, "research-group/instruments", publicId);
    }

    /**
     * Upload a notice file (image, PDF, document) to Cloudinary
     *
     * @param file The file
     * @return The secure URL of the uploaded file
     */
    public String uploadNoticeFile(MultipartFile file) throws IOException {
        String contentType = file.getContentType();
        boolean isImage = contentType != null && contentType.startsWith("image/");
        String extension = extractExtension(file.getOriginalFilename());
        String publicId = "notice-" + UUID.randomUUID() + (isImage ? "" : extension);
        return uploadFile(file, "research-group/notices", publicId, isImage ? "image" : "raw");
    }

    /**
     * Upload an instrument document (SOP or Operating Procedure) to Cloudinary
     *
     * @param file The document file
     * @return The secure URL of the uploaded document
     */
    public String uploadInstrumentDocument(MultipartFile file) throws IOException {
        String contentType = file.getContentType();
        boolean isImage = contentType != null && contentType.startsWith("image/");
        String extension = extractExtension(file.getOriginalFilename());
        String publicId = "instrument-doc-" + UUID.randomUUID() + (isImage ? "" : extension);
        return uploadFile(file, "research-group/instruments/docs", publicId, isImage ? "image" : "raw");
    }

    private String extractExtension(String filename) {
        if (filename != null && filename.contains(".")) {
            return filename.substring(filename.lastIndexOf("."));
        }
        return "";
    }

    /**
     * Fetch a file from Cloudinary, falling back to authenticated privateDownload
     * when public delivery returns 401/403 (e.g., Cloudinary PDF delivery restriction).
     */
    public ProxiedFile fetchCloudinaryFile(String fileUrl) throws IOException {
        if (fileUrl == null || fileUrl.isBlank()) {
            throw new IllegalArgumentException("File URL is required");
        }

        URI uri;
        try {
            uri = URI.create(fileUrl.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid file URL");
        }

        String host = uri.getHost();
        String cloudName = cloudinary.config.cloudName;
        if (host == null || !host.equalsIgnoreCase("res.cloudinary.com")
                || cloudName == null || !uri.getPath().startsWith("/" + cloudName + "/")) {
            throw new IllegalArgumentException("Only Cloudinary URLs for this account are allowed");
        }

        String path = uri.getPath();
        String filename = path.substring(path.lastIndexOf('/') + 1);
        String defaultContentType = filename.toLowerCase().endsWith(".pdf")
                ? "application/pdf"
                : "application/octet-stream";

        try {
            HttpResponse<byte[]> directResponse = httpClient.send(
                    HttpRequest.newBuilder(uri).GET().timeout(Duration.ofSeconds(30)).build(),
                    HttpResponse.BodyHandlers.ofByteArray());

            if (directResponse.statusCode() == 200) {
                String contentType = directResponse.headers().firstValue("Content-Type").orElse(defaultContentType);
                return new ProxiedFile(directResponse.body(), contentType, filename);
            }

            log.info("Direct Cloudinary fetch returned status {} for {}, trying authenticated download",
                    directResponse.statusCode(), fileUrl);

            // Parse /<cloudName>/<resourceType>/<deliveryType>/[v12345/]<publicId>
            String remainder = path.substring(("/" + cloudName + "/").length());
            String[] parts = remainder.split("/", 3);
            if (parts.length < 3) {
                throw new IOException("Unexpected Cloudinary URL format: " + fileUrl);
            }
            String resourceType = parts[0];
            String deliveryType = parts[1];
            String rest = parts[2];

            // Strip optional version segment (e.g. v1797131882/)
            if (rest.matches("^v\\d+/.*")) {
                rest = rest.substring(rest.indexOf('/') + 1);
            }

            String format = "";
            String publicIdWithoutExt = rest;
            int lastDot = rest.lastIndexOf('.');
            int lastSlash = rest.lastIndexOf('/');
            if (lastDot > lastSlash) {
                format = rest.substring(lastDot + 1);
                publicIdWithoutExt = rest.substring(0, lastDot);
            }

            HttpResponse<byte[]> signedResponse = fetchViaPrivateDownload(publicIdWithoutExt, format, resourceType, deliveryType);
            if (signedResponse.statusCode() != 200 && !format.isEmpty()) {
                // Fallback in case the public_id in Cloudinary includes the extension
                signedResponse = fetchViaPrivateDownload(rest, "", resourceType, deliveryType);
            }

            if (signedResponse.statusCode() == 200) {
                String contentType = signedResponse.headers().firstValue("Content-Type").orElse(defaultContentType);
                if (filename.toLowerCase().endsWith(".pdf")) {
                    contentType = "application/pdf";
                }
                return new ProxiedFile(signedResponse.body(), contentType, filename);
            }

            throw new IOException("Cloudinary authenticated download returned status " + signedResponse.statusCode());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while fetching Cloudinary file", e);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("Failed to fetch Cloudinary file: " + e.getMessage(), e);
        }
    }

    private HttpResponse<byte[]> fetchViaPrivateDownload(String publicId, String format, String resourceType, String deliveryType)
            throws Exception {
        String downloadUrl = cloudinary.privateDownload(publicId, format, ObjectUtils.asMap(
                "resource_type", resourceType,
                "type", deliveryType));
        return httpClient.send(
                HttpRequest.newBuilder(URI.create(downloadUrl)).GET().timeout(Duration.ofSeconds(30)).build(),
                HttpResponse.BodyHandlers.ofByteArray());
    }

    /**
     * Delete an image from Cloudinary
     *
     * @param publicId The public ID of the image to delete
     */
    public void deleteImage(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            log.info("Image deleted from Cloudinary: {}", publicId);
        } catch (IOException e) {
            log.error("Failed to delete image from Cloudinary: {}", publicId, e);
        }
    }
}
