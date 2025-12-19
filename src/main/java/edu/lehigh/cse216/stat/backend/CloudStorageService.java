package edu.lehigh.cse216.stat.backend;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.UUID;

/**
 * Service class for Google Cloud Storage operations.
 * Uses service account authentication to upload and download files.
 * Singleton pattern ensures single Storage client instance.
 */
public class CloudStorageService {

    private static CloudStorageService instance;
    private final Storage storage;
    private final String bucketName;

    /**
     * Private constructor - initializes the Storage service with service account credentials.
     */
    private CloudStorageService() throws IOException {
        GoogleCredentials credentials = loadCredentials();

        this.storage = StorageOptions.newBuilder()
                .setCredentials(credentials)
                .build()
                .getService();

        this.bucketName = System.getenv("GCS_BUCKET_NAME");
        if (this.bucketName == null || this.bucketName.isEmpty()) {
            throw new IOException("GCS_BUCKET_NAME environment variable not set");
        }
    }

    /**
     * Load Google credentials from environment variables.
     */
    private GoogleCredentials loadCredentials() throws IOException {
        String jsonBase64 = System.getenv("GOOGLE_SERVICE_ACCOUNT_JSON");

        if (jsonBase64 != null && !jsonBase64.isEmpty()) {
            byte[] decodedBytes = Base64.getDecoder().decode(jsonBase64);
            return GoogleCredentials.fromStream(new ByteArrayInputStream(decodedBytes));
        }

        String jsonPath = System.getenv("GOOGLE_SERVICE_ACCOUNT_PATH");
        if (jsonPath != null && !jsonPath.isEmpty()) {
            try (InputStream is = new java.io.FileInputStream(jsonPath)) {
                return GoogleCredentials.fromStream(is);
            }
        }

        throw new IOException("No Google service account credentials found. " +
                "Set GOOGLE_SERVICE_ACCOUNT_JSON or GOOGLE_SERVICE_ACCOUNT_PATH environment variable.");
    }

    /**
     * Get the singleton instance of CloudStorageService.
     */
    public static synchronized CloudStorageService getInstance() {
        if (instance == null) {
            try {
                instance = new CloudStorageService();
                System.out.println("CloudStorageService initialized successfully");
            } catch (IOException e) {
                System.err.println("Failed to initialize CloudStorageService: " + e.getMessage());
                throw new RuntimeException("Failed to initialize Cloud Storage service", e);
            }
        }
        return instance;
    }

    /**
     * Upload a file to Cloud Storage.
     *
     * @param inputStream The file content as an InputStream
     * @param fileName    The name for the file
     * @param mimeType    The MIME type of the file
     * @return FileMetadata containing the file ID and public URL
     * @throws IOException if upload fails
     */
    public FileMetadata uploadFile(InputStream inputStream, String fileName, String mimeType) throws IOException {
        // Generate unique file ID to avoid collisions
        String fileId = UUID.randomUUID().toString() + "_" + fileName;

        BlobId blobId = BlobId.of(bucketName, fileId);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(mimeType)
                .build();

        byte[] content = inputStream.readAllBytes();
        Blob blob = storage.create(blobInfo, content);

        String publicUrl = String.format("https://storage.googleapis.com/%s/%s", bucketName, fileId);

        return new FileMetadata(
                fileId,
                fileName,
                mimeType,
                content.length,
                publicUrl
        );
    }

    /**
     * Download a file from Cloud Storage as bytes.
     *
     * @param fileId The file ID (blob name)
     * @return byte array containing the file content
     */
    public byte[] downloadFileAsBytes(String fileId) {
        Blob blob = storage.get(BlobId.of(bucketName, fileId));
        if (blob == null) {
            throw new RuntimeException("File not found: " + fileId);
        }
        return blob.getContent();
    }

    /**
     * Get metadata for a file.
     *
     * @param fileId The file ID (blob name)
     * @return FileMetadata containing file information
     */
    public FileMetadata getFileMetadata(String fileId) {
        Blob blob = storage.get(BlobId.of(bucketName, fileId));
        if (blob == null) {
            throw new RuntimeException("File not found: " + fileId);
        }

        String publicUrl = String.format("https://storage.googleapis.com/%s/%s", bucketName, fileId);

        // Extract original filename from the stored fileId (UUID_originalname)
        String originalName = fileId;
        int underscoreIndex = fileId.indexOf('_');
        if (underscoreIndex > 0) {
            originalName = fileId.substring(underscoreIndex + 1);
        }

        return new FileMetadata(
                fileId,
                originalName,
                blob.getContentType(),
                blob.getSize(),
                publicUrl
        );
    }

    /**
     * Get the public URL for a file.
     *
     * @param fileId The file ID
     * @return The public URL
     */
    public String getPublicUrl(String fileId) {
        return String.format("https://storage.googleapis.com/%s/%s", bucketName, fileId);
    }
}
