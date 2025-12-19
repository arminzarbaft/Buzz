package edu.lehigh.cse216.stat.backend;

/**
 * SimpleRequest provides a format for clients to present user and message
 * strings to the server.
 *
 * @param mUser    The username associated with the request.
 * @param mMessage The message content being provided by the client.
 * @param mGoogleId The googleId of the user making the request
 */
public record SimpleRequest(String mUser, String mMessage, String mGoogleId) {}
