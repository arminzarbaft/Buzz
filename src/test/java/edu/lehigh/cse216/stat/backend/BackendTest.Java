package edu.lehigh.cse216.stat.backend;

import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;
import java.io.*;
import java.net.*;
import com.google.gson.*;

public class AppTest extends TestCase{

    private static final Gson gson = new Gson();

    public static void main(String[] args) throws Exception {
        // Start your Javalin app on a different port so tests can run
        new Thread(() -> App.main_uses_database(null)).start();
        Thread.sleep(2000); // wait for server to start

        testPostMessage();
        testGetMessages();
        testPutLike();
        testGetInvalidId();
    }

    private static void testPostMessage() throws Exception {
        String json = "{ \"mUser\": \"Alice\", \"mMessage\": \"Hello world!\" }";
        String response = sendHttpRequest("http://localhost:8080/messages", "POST", json);
        if (response.contains("ok")) {
            System.out.println("POST /messages passed");
        } else {
            System.out.println("POST /messages failed → " + response);
        }
    }

    private static void testGetMessages() throws Exception {
        String response = sendHttpRequest("http://localhost:8080/messages", "GET", null);
        if (response.contains("Hello world!")) {
            System.out.println("GET /messages passed");
        } else {
            System.out.println("GET /messages failed → " + response);
        }
    }

    private static void testPutLike() throws Exception {
        // Create a message to get its id
        String postJson = "{ \"mUser\": \"Bob\", \"mMessage\": \"Testing likes\" }";
        String postResponse = sendHttpRequest("http://localhost:8080/messages", "POST", postJson);

        JsonObject obj = JsonParser.parseString(postResponse).getAsJsonObject();
        int id = obj.get("data").getAsInt();

        // Now send PUT request
        String putJson = String.format("{ \"id\": %d }", id);
        String response = sendHttpRequest("http://localhost:8080/messages", "PUT", putJson);
        if (response.contains("like incremented")) {
            System.out.println("PUT /messages passed");
        } else {
            System.out.println("PUT /messages failed → " + response);
        }
    }

    private static void testGetInvalidId() throws Exception {
        String response = sendHttpRequest("http://localhost:8080/messages/9999", "GET", null);
        if (response.contains("error")) {
            System.out.println("GET /messages/9999 passed");
        } else {
            System.out.println("GET /messages/9999 failed → " + response);
        }
    }

    private static String sendHttpRequest(String urlStr, String method, String jsonBody) throws Exception {
        try {
            URI uri = new URI("https://example.com");
            URL url = uri.toURL();
        } catch (URISyntaxException | MalformedURLException e) {
            e.printStackTrace();
        }
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoInput(true);

        if (jsonBody != null) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes());
                os.flush();
            }
        }

        InputStream inputStream = (conn.getResponseCode() < 400)
                ? conn.getInputStream()
                : conn.getErrorStream();

        BufferedReader in = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null) {
            response.append(line);
        }
        in.close();

        return response.toString();
    }
}
