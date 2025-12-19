package main.java.edu.lehigh.cse216.stat.backend;


import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.auth.oauth2.GooglePublicKeysManager;
import com.google.api.client.googleapis.util.Utils;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;

/**
 * This class loads the Google OAuth Client ID from the environment variable
 * and uses it to validate ID tokens received from the client.
 */
public class GoogleAuthVerifier {
    private static final String CLIENT_ID = System.getenv("GOOGLE_CLIENT_ID"); // set in .env or deployment config
    private static final NetHttpTransport transport = new NetHttpTransport();
    private static final GsonFactory jsonFactory = GsonFactory.getDefaultInstance();


    /**
     * Verifies a Google ID token string and returns the token payload if the token is valid.
     * This method checks that:
     * The token is correctly signed by Google.
     * The token's audience matches the server's Google OAuth client ID.+
     * If the token is invalid or an error occurs during verification, this method returns null.
     *
     * @param idTokenString the raw ID token string received from the client
     * @return the GoogleIdToken.Payload if verification succeeds; otherwise null
     */
    public static GoogleIdToken.Payload verifyToken(String idTokenString) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(transport, jsonFactory)
                    .setAudience(Collections.singletonList(CLIENT_ID))
                    .build();


            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken != null) {
                return idToken.getPayload();
            } else {
                System.out.println("Invalid ID token");
                return null;
            }
        } catch (GeneralSecurityException | IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
