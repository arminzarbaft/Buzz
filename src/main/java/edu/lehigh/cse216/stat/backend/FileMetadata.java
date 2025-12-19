package edu.lehigh.cse216.stat.backend;

/**
 * Immutable record representing file metadata from Google Drive.
 * Used for API responses and internal file tracking.
 *
 * @param fileId      The Google Drive file ID
 * @param fileName    The original file name
 * @param mimeType    The MIME type of the file (e.g., "application/pdf")
 * @param fileSize    The file size in bytes
 * @param webViewLink The shareable Google Drive view link
 */
public record FileMetadata(
    String fileId,
    String fileName,
    String mimeType,
    long fileSize,
    String webViewLink
) {}
