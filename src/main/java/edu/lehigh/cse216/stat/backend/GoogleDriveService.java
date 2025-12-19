package edu.lehigh.cse216.stat.backend;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.InputStreamContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.Permission;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Collections;

/**
 * Service class for Google Drive API operations.
 * Uses service account authentication to upload and download files.
 * Singleton pattern ensures single Drive client instance.
 */
public class GoogleDriveService {

    private static GoogleDriveService instance;
    private final Drive driveService;
    private final String folderId;

    /**
     * Private constructor - initializes the Drive service with service account credentials.
     * Credentials are loaded from environment variables.
     */
    private GoogleDriveService() throws IOException, GeneralSecurityException {
        GoogleCredentials credentials = loadCredentials();

        this.driveService = new Drive.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials))
                .setApplicationName("stat-backend")
                .build();

        this.folderId = System.getenv("GOOGLE_DRIVE_FOLDER_ID");
    }

    /**
     * Load Google credentials from environment variables.
     * Supports two methods:
     * 1. GOOGLE_SERVICE_ACCOUNT_JSON - Base64 encoded JSON string
     * 2. GOOGLE_SERVICE_ACCOUNT_PATH - Path to JSON file
     */
    private GoogleCredentials loadCredentials() throws IOException {
        String jsonBase64 = System.getenv("GOOGLE_SERVICE_ACCOUNT_JSON");

        if (jsonBase64 != null && !jsonBase64.isEmpty()) {
            byte[] decodedBytes = Base64.getDecoder().decode(jsonBase64);
            return GoogleCredentials.fromStream(new ByteArrayInputStream(decodedBytes))
                    .createScoped(Collections.singleton(DriveScopes.DRIVE_FILE));
        }

        String jsonPath = System.getenv("GOOGLE_SERVICE_ACCOUNT_PATH");
        if (jsonPath != null && !jsonPath.isEmpty()) {
            try (InputStream is = new java.io.FileInputStream(jsonPath)) {
                return GoogleCredentials.fromStream(is)
                        .createScoped(Collections.singleton(DriveScopes.DRIVE_FILE));
            }
        }

        throw new IOException("No Google service account credentials found. " +
                "Set GOOGLE_SERVICE_ACCOUNT_JSON or GOOGLE_SERVICE_ACCOUNT_PATH environment variable.");
    }

    /**
     * Get the singleton instance of GoogleDriveService.
     * Thread-safe initialization.
     *
     * @return The GoogleDriveService instance
     * @throws RuntimeException if initialization fails
     */
    public static synchronized GoogleDriveService getInstance() {
        if (instance == null) {
            try {
                instance = new GoogleDriveService();
                System.out.println("GoogleDriveService initialized successfully");
            } catch (IOException | GeneralSecurityException e) {
                System.err.println("Failed to initialize GoogleDriveService: " + e.getMessage());
                throw new RuntimeException("Failed to initialize Google Drive service", e);
            }
        }
        return instance;
    }

    /**
     * Upload a file to Google Drive.
     *
     * @param inputStream The file content as an InputStream
     * @param fileName    The name for the file
     * @param mimeType    The MIME type of the file
     * @return FileMetadata containing the file ID and view link
     * @throws IOException if upload fails
     */
    public FileMetadata uploadFile(InputStream inputStream, String fileName, String mimeType) throws IOException {
        File fileMetadata = new File();
        fileMetadata.setName(fileName);

        if (folderId != null && !folderId.isEmpty()) {
            fileMetadata.setParents(Collections.singletonList(folderId));
        }

        InputStreamContent mediaContent = new InputStreamContent(mimeType, inputStream);

        File uploadedFile = driveService.files().create(fileMetadata, mediaContent)
                .setFields("id, name, mimeType, size, webViewLink")
                .execute();

        makeFilePublic(uploadedFile.getId());

        String webViewLink = uploadedFile.getWebViewLink();
        if (webViewLink == null) {
            webViewLink = "https://drive.google.com/file/d/" + uploadedFile.getId() + "/view";
        }

        return new FileMetadata(
                uploadedFile.getId(),
                uploadedFile.getName(),
                uploadedFile.getMimeType(),
                uploadedFile.getSize() != null ? uploadedFile.getSize() : 0L,
                webViewLink
        );
    }

    /**
     * Make a file publicly accessible (anyone with link can view).
     *
     * @param fileId The Google Drive file ID
     * @throws IOException if permission update fails
     */
    private void makeFilePublic(String fileId) throws IOException {
        Permission permission = new Permission()
                .setType("anyone")
                .setRole("reader");

        driveService.permissions().create(fileId, permission).execute();
    }

    /**
     * Download a file from Google Drive.
     *
     * @param fileId The Google Drive file ID
     * @return InputStream containing the file content
     * @throws IOException if download fails
     */
    public InputStream downloadFile(String fileId) throws IOException {
        return driveService.files().get(fileId)
                .executeMediaAsInputStream();
    }

    /**
     * Download a file as a byte array (useful for caching).
     *
     * @param fileId The Google Drive file ID
     * @return byte array containing the file content
     * @throws IOException if download fails
     */
    public byte[] downloadFileAsBytes(String fileId) throws IOException {
        try (InputStream is = downloadFile(fileId)) {
            return is.readAllBytes();
        }
    }

    /**
     * Get metadata for a file without downloading content.
     *
     * @param fileId The Google Drive file ID
     * @return FileMetadata containing file information
     * @throws IOException if metadata fetch fails
     */
    public FileMetadata getFileMetadata(String fileId) throws IOException {
        File file = driveService.files().get(fileId)
                .setFields("id, name, mimeType, size, webViewLink")
                .execute();

        String webViewLink = file.getWebViewLink();
        if (webViewLink == null) {
            webViewLink = "https://drive.google.com/file/d/" + file.getId() + "/view";
        }

        return new FileMetadata(
                file.getId(),
                file.getName(),
                file.getMimeType(),
                file.getSize() != null ? file.getSize() : 0L,
                webViewLink
        );
    }

    /**
     * Get the public view link for a file.
     *
     * @param fileId The Google Drive file ID
     * @return The shareable view link
     */
    public String getPublicViewLink(String fileId) {
        return "https://drive.google.com/file/d/" + fileId + "/view";
    }

    /**
     * Get the direct download link for a file.
     *
     * @param fileId The Google Drive file ID
     * @return The direct download link
     */
    public String getDownloadLink(String fileId) {
        return "https://drive.google.com/uc?export=download&id=" + fileId;
    }
}
