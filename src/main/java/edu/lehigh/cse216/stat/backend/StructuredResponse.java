package edu.lehigh.cse216.stat.backend;

/**
 * StructuredResponse provides a common format for success and failure messages,
 * with an optional payload of type {@code Object} that can be converted into JSON.
 *
 * @param mStatus  Indicates whether the response represents success (e.g., "ok")
 *                 or an error (e.g., "error").
 * @param mMessage A human-readable message, typically used when {@code mStatus}
 *                 indicates an error or when {@code mData} is null.
 * @param mData    A JSON-friendly object containing additional data to send to the client.
 */
public record StructuredResponse(String mStatus, String mMessage, Object mData) {

    /**
     * Constructs a {@code StructuredResponse} record.
     * If {@code mStatus} is null, it defaults to "invalid".
     *
     * @param mStatus  The status of the response, typically "ok" or "error".
     * @param mMessage The message to accompany the response, often used for error details.
     * @param mData    Optional data payload for the response.
     */
    public StructuredResponse {
        mStatus = (mStatus != null) ? mStatus : "invalid";
    }
}
