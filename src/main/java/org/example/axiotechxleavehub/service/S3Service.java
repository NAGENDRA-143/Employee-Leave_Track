package org.example.axiotechxleavehub.service;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import org.example.axiotechxleavehub.dto.response.ProfileUploadResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import jakarta.annotation.PostConstruct;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class S3Service {

    private static final Logger log =
            LoggerFactory.getLogger(S3Service.class);

    /** Bucket used for all profile / document uploads */
    public static final String PROFILE_BUCKET = "axiotechx-leave-hub";

    /** Maximum allowed file size for profile images: 4 MB */
    private static final long MAX_PROFILE_SIZE_BYTES = 4L * 1024 * 1024;

    /** Maximum allowed file size for PDF documents: 2 MB */
    private static final long MAX_PDF_SIZE_BYTES = 2L * 1024 * 1024;

    /** Longest edge kept when storing a profile image */
    private static final int MAX_IMAGE_EDGE_PX = 1600;

    /** Allowed MIME types for profile images */
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg"
    );

    /** Allowed file extensions for profile images */
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("png", "jpg", "jpeg");

    @Value("${aws.s3.region:ap-south-1}")
    private String region;

    @Value("${aws.s3.endpoint:}")
    private String endpoint;

    @Value("${aws.s3.public-endpoint:}")
    private String publicEndpoint;

    @Value("${aws.s3.access-key-id:}")
    private String accessKey;

    @Value("${aws.s3.secret-access-key:}")
    private String secretKey;

    @Value("${aws.s3.bucket:}")
    private String defaultBucket;

    @Value("${aws.s3.path-style-access-enabled:false}")
    private boolean pathStyleEnabled;

    private S3Client s3;
    private S3Presigner presigner;

    @PostConstruct
    public void init() {

        var creds = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey)
        );

        var r = Region.of(region);

        var s3b = S3Client.builder()
                .region(r)
                .credentialsProvider(creds);

        var preb = S3Presigner.builder()
                .region(r)
                .credentialsProvider(creds);

        if (endpoint != null && !endpoint.isBlank()) {
            s3b = s3b.endpointOverride(URI.create(endpoint));
        }

        String signingEndpoint = clientFacingEndpoint();

        if (!signingEndpoint.isBlank()) {
            preb = preb.endpointOverride(
                    URI.create(signingEndpoint)
            );
        }

        if (pathStyleEnabled) {
            S3Configuration cfg = S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build();

            s3b = s3b.serviceConfiguration(cfg);
            preb = preb.serviceConfiguration(cfg);
        }

        s3 = s3b.build();
        presigner = preb.build();
    }

    public String generatePresignedPutUrl(
            String bucket,
            String key,
            long expirySeconds) {

        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        PutObjectPresignRequest presignReq =
                PutObjectPresignRequest.builder()
                        .putObjectRequest(putReq)
                        .signatureDuration(
                                Duration.ofSeconds(expirySeconds)
                        )
                        .build();

        PresignedPutObjectRequest presigned =
                presigner.presignPutObject(presignReq);

        return presigned.url().toString();
    }

    public Optional<Instant> findLastModified(
            String bucket,
            String key) {

        try {
            return Optional.of(
                    s3.headObject(
                            HeadObjectRequest.builder()
                                    .bucket(bucket)
                                    .key(key)
                                    .build()
                    ).lastModified()
            );

        } catch (NoSuchKeyException e) {
            return Optional.empty();

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                return Optional.empty();
            }

            throw e;
        }
    }

    public static String profileImageKey(
            String profileType,
            Object entityId) {

        return "profiles/"
                + profileType.toLowerCase()
                + "/"
                + entityId
                + ".png";
    }

    public String generatePresignedGetUrl(
            String bucket,
            String key,
            long expirySeconds) {

        GetObjectRequest getReq = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        GetObjectPresignRequest presignReq =
                GetObjectPresignRequest.builder()
                        .getObjectRequest(getReq)
                        .signatureDuration(
                                Duration.ofSeconds(expirySeconds)
                        )
                        .build();

        PresignedGetObjectRequest presigned =
                presigner.presignGetObject(presignReq);

        return presigned.url().toString();
    }

    public void uploadMultipart(
            String bucket,
            String key,
            MultipartFile file) throws Exception {

        try (InputStream is = file.getInputStream()) {

            PutObjectRequest req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3.putObject(
                    req,
                    RequestBody.fromInputStream(is, file.getSize())
            );
        }
    }

    public String getDefaultBucket() {
        return defaultBucket;
    }

    private String clientFacingEndpoint() {

        if (publicEndpoint != null && !publicEndpoint.isBlank()) {
            return publicEndpoint.trim();
        }

        return endpoint == null ? "" : endpoint.trim();
    }

    public String buildObjectUrl(String bucket, String key) {

        String base = clientFacingEndpoint();

        if (!base.isBlank()) {

            String e = base.endsWith("/")
                    ? base.substring(0, base.length() - 1)
                    : base;

            return e + "/" + bucket + "/" + key;
        }

        return "https://" + bucket + ".s3.amazonaws.com/" + key;
    }

    /**
     * Validates and uploads a profile image to S3.
     * All profile images are converted to PNG.
     */
    public ProfileUploadResponseDTO uploadProfileImage(
            String folder,
            String profileType,
            UUID entityId,
            MultipartFile file) throws Exception {

        // Validate file presence
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "File must not be empty"
            );
        }

        // Validate file size
        if (file.getSize() > MAX_PROFILE_SIZE_BYTES) {

            throw new IllegalArgumentException(
                    "File size exceeds the maximum allowed limit of 4 MB. Uploaded size: "
                            + (file.getSize() / (1024 * 1024))
                            + " MB"
            );
        }

        // Validate MIME type
        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().toLowerCase();

        if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {

            throw new IllegalArgumentException(
                    "Invalid file type '" + file.getContentType()
                            + "'. Only PNG and JPG/JPEG images are allowed."
            );
        }

        // Convert image to PNG
        byte[] pngImageBytes = convertImageToPng(
                file.getInputStream(),
                contentType
        );

        // Generate object key
        String objectKey = folder.toLowerCase() + "/"
                + profileType.toLowerCase() + "/"
                + entityId.toString() + ".png";

        log.info(
                "Uploading profile image to bucket={} key={} (converted to PNG)",
                PROFILE_BUCKET,
                objectKey
        );

        // Upload PNG to S3
        PutObjectRequest req = PutObjectRequest.builder()
                .bucket(PROFILE_BUCKET)
                .key(objectKey)
                .contentType("image/png")
                .contentLength((long) pngImageBytes.length)
                .build();

        s3.putObject(
                req,
                RequestBody.fromBytes(pngImageBytes)
        );

        // Build response
        ProfileUploadResponseDTO response =
                new ProfileUploadResponseDTO();

        response.setFolder(folder);
        response.setProfileType(profileType);
        response.setEntityId(entityId.toString());
        response.setObjectKey(objectKey);
        response.setFileName(file.getOriginalFilename());
        response.setContentType("image/png");
        response.setSizeBytes((long) pngImageBytes.length);
        response.setObjectUrl(
                buildObjectUrl(PROFILE_BUCKET, objectKey)
        );

        log.info(
                "Profile image uploaded successfully as PNG: key={} size={} bytes",
                objectKey,
                pngImageBytes.length
        );

        return response;
    }

    /**
     * Uploads a PDF document to S3.
     */
    public ProfileUploadResponseDTO uploadProfilePdf(
            String folder,
            String profileType,
            UUID entityId,
            byte[] pdfBytes) {

        // Validate content presence
        if (pdfBytes == null || pdfBytes.length == 0) {

            throw new IllegalArgumentException(
                    "PDF content must not be empty"
            );
        }

        // Validate file size
        if (pdfBytes.length > MAX_PDF_SIZE_BYTES) {

            throw new IllegalArgumentException(
                    "File size exceeds the maximum allowed limit of 2 MB. Generated size: "
                            + (pdfBytes.length / (1024 * 1024))
                            + " MB"
            );
        }

        // Basic PDF signature check
        if (pdfBytes.length < 5
                || pdfBytes[0] != '%'
                || pdfBytes[1] != 'P'
                || pdfBytes[2] != 'D'
                || pdfBytes[3] != 'F'
                || pdfBytes[4] != '-') {

            throw new IllegalArgumentException(
                    "Invalid file content. Expected a valid PDF document."
            );
        }

        String objectKey = folder.toLowerCase() + "/"
                + profileType.toLowerCase() + "/"
                + entityId.toString() + ".pdf";

        log.info(
                "Uploading PDF document to bucket={} key={}",
                PROFILE_BUCKET,
                objectKey
        );

        PutObjectRequest req = PutObjectRequest.builder()
                .bucket(PROFILE_BUCKET)
                .key(objectKey)
                .contentType("application/pdf")
                .contentLength((long) pdfBytes.length)
                .build();

        s3.putObject(
                req,
                RequestBody.fromBytes(pdfBytes)
        );

        ProfileUploadResponseDTO response =
                new ProfileUploadResponseDTO();

        response.setFolder(folder);
        response.setProfileType(profileType);
        response.setEntityId(entityId.toString());
        response.setObjectKey(objectKey);
        response.setFileName(entityId + ".pdf");
        response.setContentType("application/pdf");
        response.setSizeBytes((long) pdfBytes.length);
        response.setObjectUrl(
                buildObjectUrl(PROFILE_BUCKET, objectKey)
        );

        log.info(
                "PDF uploaded successfully: key={} size={} bytes",
                objectKey,
                pdfBytes.length
        );

        return response;
    }

    /**
     * Converts PNG/JPG/JPEG images to PNG format.
     */
    private byte[] convertImageToPng(
            InputStream imageInputStream,
            String mimeType) throws Exception {

        try {

            byte[] originalBytes =
                    imageInputStream.readAllBytes();

            BufferedImage bufferedImage = ImageIO.read(
                    new ByteArrayInputStream(originalBytes)
            );

            if (bufferedImage == null) {

                throw new IllegalArgumentException(
                        "Unable to read image. Ensure the file is a valid image."
                );
            }

            bufferedImage = applyExifOrientation(
                    bufferedImage,
                    readExifOrientation(originalBytes)
            );

            bufferedImage = downscaleToFit(bufferedImage);

            ByteArrayOutputStream baos =
                    new ByteArrayOutputStream();

            if (!ImageIO.write(bufferedImage, "png", baos)) {

                throw new IllegalArgumentException(
                        "Failed to convert image to PNG format."
                );
            }

            return baos.toByteArray();

        } catch (Exception e) {

            log.error(
                    "Failed to convert image to PNG format: {}",
                    e.getMessage(),
                    e
            );

            throw new Exception(
                    "Failed to convert image to PNG format: "
                            + e.getMessage(),
                    e
            );
        }
    }

    /**
     * Reads the EXIF orientation of an image.
     */
    private int readExifOrientation(byte[] imageBytes) {

        try {

            Metadata metadata =
                    ImageMetadataReader.readMetadata(
                            new ByteArrayInputStream(imageBytes)
                    );

            ExifIFD0Directory exif =
                    metadata.getFirstDirectoryOfType(
                            ExifIFD0Directory.class
                    );

            if (exif != null
                    && exif.containsTag(
                    ExifIFD0Directory.TAG_ORIENTATION
            )) {

                return exif.getInt(
                        ExifIFD0Directory.TAG_ORIENTATION
                );
            }

        } catch (Exception e) {

            log.debug(
                    "No usable EXIF orientation: {}",
                    e.getMessage()
            );
        }

        return 1;
    }

    /**
     * Corrects image orientation using EXIF metadata.
     */
    private BufferedImage applyExifOrientation(
            BufferedImage source,
            int orientation) {

        if (orientation < 2 || orientation > 8) {
            return source;
        }

        int w = source.getWidth();
        int h = source.getHeight();

        AffineTransform transform = switch (orientation) {

            case 2 -> new AffineTransform(
                    -1, 0, 0, 1, w, 0
            );

            case 3 -> new AffineTransform(
                    -1, 0, 0, -1, w, h
            );

            case 4 -> new AffineTransform(
                    1, 0, 0, -1, 0, h
            );

            case 5 -> new AffineTransform(
                    0, 1, 1, 0, 0, 0
            );

            case 6 -> new AffineTransform(
                    0, 1, -1, 0, h, 0
            );

            case 7 -> new AffineTransform(
                    0, -1, -1, 0, h, w
            );

            default -> new AffineTransform(
                    0, -1, 1, 0, 0, w
            );
        };

        boolean swapsSides = orientation >= 5;

        int type = source.getType() == BufferedImage.TYPE_CUSTOM
                ? BufferedImage.TYPE_INT_ARGB
                : source.getType();

        BufferedImage upright = new BufferedImage(
                swapsSides ? h : w,
                swapsSides ? w : h,
                type
        );

        Graphics2D g = upright.createGraphics();

        try {
            g.drawImage(source, transform, null);
        } finally {
            g.dispose();
        }

        return upright;
    }

    /**
     * Resizes an image while maintaining its aspect ratio.
     */
    private BufferedImage downscaleToFit(BufferedImage source) {

        int width = source.getWidth();
        int height = source.getHeight();

        int longest = Math.max(width, height);

        if (longest <= MAX_IMAGE_EDGE_PX) {
            return source;
        }

        double scale = (double) MAX_IMAGE_EDGE_PX / longest;

        int targetWidth = Math.max(
                1,
                (int) Math.round(width * scale)
        );

        int targetHeight = Math.max(
                1,
                (int) Math.round(height * scale)
        );

        BufferedImage scaled = new BufferedImage(
                targetWidth,
                targetHeight,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g = scaled.createGraphics();

        try {

            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR
            );

            g.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );

            g.drawImage(
                    source,
                    0,
                    0,
                    targetWidth,
                    targetHeight,
                    null
            );

        } finally {
            g.dispose();
        }

        log.info(
                "Downscaled image from {}x{} to {}x{}",
                width,
                height,
                targetWidth,
                targetHeight
        );

        return scaled;
    }
}