package edu.lehigh.cse216.stat.backend;

// Javalin package for creating HTTP GET, PUT, POST, etc routes
import io.javalin.Javalin;
import io.javalin.http.UploadedFile;
// import main.java.edu.lehigh.cse216.stat.backend.GoogleAuthVerifier;
import main.java.edu.lehigh.cse216.stat.backend.GoogleAuthVerifier;

import java.io.InputStream; 
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

// Import Google's JSON library
import com.google.gson.*;
// This constant indicates the path to our back-end server (change to your own)

/**
 * A Javalin-based HTTP server. There are different mains that demonstrate
 * different functionality.
 */
public class App {
    /**
     * Main entry point for the server.
     * Uncomment one of the available mains to run a specific configuration.
     *
     * @param args Command-line arguments (unused)
     */
    public static void main(String[] args) {
        // main_helloworld(args);
        // main_inMemory_datastore(args);
        main_uses_database(args);
    }

   
    /**
     * A simple webserver that connects to and uses a database.
     * Uses default port; customizes the logger.
     * 
     * Reads arguments from the environment and then uses those arguments to connect
     * to the database.
     * Either DATABASE_URI should be set, or the values of POSTGRES_{IP, PORT, USER,
     * PASS, DBNAME}.
     * 
     * Features yet to be implemented:
     * Supports GET to /messages to retrieve all messages (without their body)
     * Supports POST to /messages to create a new message
     * Supports {GET, PUT, DELETE} to /messages/{id} to do associated action on
     * message with given id
     * Starts the main Javalin server that connects to a live database.
     * <p>
     * Supports GET, POST, PUT, and DELETE requests for managing messages.
     * Also includes endpoints for liking and unliking posts.
     *
     * @param args Command-line arguments (unused)
     */
    public static void main_uses_database(String[] args) {
        /* holds connection to the database created from environment variables */
        Database db = Database.getDatabase();

        // our javalin app on which most operations must be performed
        Javalin app = Javalin
                .create(
                        config -> {
                            config.requestLogger.http(
                                    (ctx, ms) -> {
                                        System.out.printf("%s%n", "=".repeat(42));
                                        System.out.printf("%s\t%s\t%s%nfull url: %s%n", ctx.scheme(),
                                                ctx.method().name(), ctx.path(), ctx.fullUrl());
                                    });
                        });
        if ("True".equalsIgnoreCase(System.getenv("CORS_ENABLED"))) {
            final String acceptCrossOriginRequestsFrom = "*";
            final String acceptedCrossOriginRoutes = "GET,PUT,POST,DELETE,OPTIONS";
            final String supportedRequestHeaders = "Content-Type,Authorization,X-Requested-With,Content-Length,Accept,Origin";
            enableCORS(app, acceptCrossOriginRequestsFrom, acceptedCrossOriginRoutes, supportedRequestHeaders);
        }

        // gson provides us a way to turn JSON into objects, and objects into JSON.
        //
        // NB: it must be final, so that it can be accessed from our lambdas
        //
        // NB: Gson is thread-safe. See
        // https://stackoverflow.com/questions/10380835/is-it-ok-to-use-gson-instance-as-a-static-field-in-a-model-bean-reuse
        final Gson gson = new Gson();

        // File upload constants
        final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
        final Set<String> ALLOWED_MIME_TYPES = Set.of(
                "image/jpeg", "image/png", "image/gif",
                "application/pdf",
                "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        );

        /* ----- the server routing logic will go here ----- */
        // GET
        // used to print all messages to our main page
        app.get("/messages", ctx -> {
            ctx.status(200); // status 200 OK
            ctx.contentType("application/json"); // MIME type of JSON
            StructuredResponse resp = new StructuredResponse("ok", null, db.selectAll());
            ctx.result(gson.toJson(resp)); // return JSON representation of response
        });

        // GET /messages/{id}
        // we could use this to print all messages posted by a given user
        app.get("/messages/{id}", ctx -> {
            // NB: the {} syntax "/messages/{id}" does not allow slashes ('/') as part of
            // the parameter
            // NB: the <> syntax "/messages/<id>" allows slashes ('/') as part of the
            // parameter
            int idx = Integer.parseInt(ctx.pathParam("id"));

            // NB: even on error, we return 200, but with a JSON object that describes the
            // error.
            ctx.status(200); // status 200 OK
            ctx.contentType("application/json"); // MIME type of JSON

            Database.PostRowData data = db.selectOne(idx);
            StructuredResponse resp = null;
            if (data == null) { // row not found, so return an error response
                resp = new StructuredResponse("error", "Data with row id " + idx + " not found", null);
            } else { // we found it, so just return the data
                resp = new StructuredResponse("ok", null, data);
            }

            ctx.result(gson.toJson(resp)); // return JSON representation of response
        });

        // POST - supports both JSON and multipart form-data (with file upload)
        app.post("/messages", ctx -> {
            ctx.contentType("application/json");
            StructuredResponse resp = null;

            String user;
            String googleId;
            String message;
            String link = null;    // for regular hyperlinks (mLink)
            Long fileId = null;    // for uploaded file ID (mFileId - foreign key to Files table)
         

            // Check if request is multipart (file upload) or JSON
            String contentType = ctx.header("Content-Type");
            boolean isMultipart = contentType != null && contentType.contains("multipart/form-data");

            if (isMultipart) {
                // Handle multipart form-data with optional file
                user = ctx.formParam("user");
                googleId = ctx.formParam("googleId");
                message = ctx.formParam("message");

                // Check for uploaded file
                UploadedFile uploadedFile = ctx.uploadedFile("file");
                if (uploadedFile != null) {
                    // Validate file size
                    if (uploadedFile.size() > MAX_FILE_SIZE) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File size exceeds 10MB limit", null)));
                        return;
                    }

                    // Validate MIME type
                    String mimeType = uploadedFile.contentType();
                    if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error",
                                "File type not allowed. Allowed types: PDF, PNG, JPG, GIF, DOC, DOCX", null)));
                        return;
                    }

                    try {
                        // Upload to Google Cloud Storage
                        CloudStorageService storageService = CloudStorageService.getInstance();
                        FileMetadata metadata = storageService.uploadFile(
                                uploadedFile.content(),
                                uploadedFile.filename(),
                                mimeType
                        );
                        String driveFileUrl = metadata.webViewLink();
                        System.out.println("File uploaded to GCS: " + metadata.fileName() + " -> " + driveFileUrl);

                        // Get user ID and insert into Files table
                        Integer userId = db.getUserIdByGoogleId(googleId);
                        if (userId != null) {
                            fileId = db.insertFile(driveFileUrl, userId.longValue());
                            System.out.println("File record created with ID: " + fileId);
                        } else {
                            System.err.println("Could not find user ID for googleId: " + googleId);
                        }
                    } catch (Exception e) {
                        System.err.println("File upload failed: " + e.getMessage());
                        ctx.status(500);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File upload failed: " + e.getMessage(), null)));
                        return;
                    }
                }
            } else {
                // Handle JSON request
                JsonObject json = gson.fromJson(ctx.body(), JsonObject.class);
                user = json.get("user").getAsString();
                googleId = json.get("googleId").getAsString();
                message = json.get("message").getAsString();

                if (json.has("mLink") && !json.get("mLink").isJsonNull()) {
                    link = json.get("mLink").getAsString();
                }
            }

            // Validate required fields
            if (user == null || googleId == null || message == null) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "Missing required fields: user, googleId, message", null)));
                return;
            }

            // Insert into database
            int newId = db.insertRow(user, message, googleId, link, fileId);
            if (newId == -1) {
                resp = new StructuredResponse("error", "error performing insertion", null);
            } else {
                resp = new StructuredResponse("ok", Integer.toString(newId), null);
            }

            ctx.result(gson.toJson(resp));
        });

        // PUT (LIKE/UNLIKE)
        // LIKE
        app.put("/messages/{id}/like", ctx -> {
            ctx.contentType("application/json");

            int postId = Integer.parseInt(ctx.pathParam("id"));

            JsonObject body = gson.fromJson(ctx.body(), JsonObject.class);
            String googleId = body.get("googleId").getAsString();

            System.out.println("PUT /messages/" + postId + "/like by " + googleId);

            // 1. Increment the like counter on the post
            int result = db.incrementLike(postId);

            // 2. Record that this user liked the post
            boolean ok = db.likePost(postId, googleId);

            StructuredResponse resp;

            if (result > 0 && ok) {
                resp = new StructuredResponse("ok", "like added", null);
            } else if (result == 0) {
                resp = new StructuredResponse("error", "no post found with that id", null);
            } else {
                resp = new StructuredResponse("error", "database error", null);
            }

            ctx.result(gson.toJson(resp));
        });

        // UNLIKE
        app.put("/messages/{id}/unlike", ctx -> {
            ctx.contentType("application/json");

            int postId = Integer.parseInt(ctx.pathParam("id"));
            JsonObject body = gson.fromJson(ctx.body(), JsonObject.class);
            String googleId = body.get("googleId").getAsString();

            System.out.println("PUT /messages/" + postId + "/unlike by " + googleId);

            // 1. Remove the like record from user_post_likes
            boolean ok = db.unlikePost(postId, googleId);

            // 2. Decrement the like counter
            int result = db.decrementLike(postId);

            StructuredResponse resp;

            if (result > 0 && ok) {
                resp = new StructuredResponse("ok", "like removed", null);
            } else if (result == 0) {
                resp = new StructuredResponse("error", "no post found with that id", null);
            } else {
                resp = new StructuredResponse("error", "database error", null);
            }

            ctx.result(gson.toJson(resp));
        });

        // get all liked post of a user
        app.get("/messages/liked/list", ctx -> {
            ctx.contentType("application/json");

            String googleId = ctx.queryParam("googleId");

            if (googleId == null) {
                ctx.result(gson.toJson(new StructuredResponse("error", "missing googleId", null)));
                return;
            }

            System.out.println("GET /messages/liked?googleId=" + googleId);

            List<Integer> likedPosts = db.getLikedPostIds(googleId);

            StructuredResponse resp = new StructuredResponse("ok", null, likedPosts);
            ctx.result(gson.toJson(resp));
        });

        // DISLIKE
        app.put("/messages/{id}/dislike", ctx -> {
            ctx.contentType("application/json");

            int postId = Integer.parseInt(ctx.pathParam("id"));
            JsonObject body = gson.fromJson(ctx.body(), JsonObject.class);
            String googleId = body.get("googleId").getAsString();

            System.out.println("PUT /messages/" + postId + "/dislike by " + googleId);

            boolean ok = db.dislikePost(postId, googleId);
            int result = db.incrementDislike(postId);

            StructuredResponse resp;

            if (result > 0 && ok) {
                resp = new StructuredResponse("ok", "dislike added", null);
            } else if (result == 0) {
                resp = new StructuredResponse("error", "no post found with that id", null);
            } else {
                resp = new StructuredResponse("error", "database error", null);
            }

            ctx.result(gson.toJson(resp));
        });

        // UNDISLIKE
        app.put("/messages/{id}/undislike", ctx -> {
            ctx.contentType("application/json");

            int postId = Integer.parseInt(ctx.pathParam("id"));
            JsonObject body = gson.fromJson(ctx.body(), JsonObject.class);
            String googleId = body.get("googleId").getAsString();

            System.out.println("PUT /messages/" + postId + "/undislike by " + googleId);

            boolean ok = db.undislikePost(postId, googleId);
            int result = db.decrementDislike(postId);

            StructuredResponse resp;

            if (result > 0 && ok) {
                resp = new StructuredResponse("ok", "dislike removed", null);
            } else if (result == 0) {
                resp = new StructuredResponse("error", "no post found with that id", null);
            } else {
                resp = new StructuredResponse("error", "database error", null);
            }

            ctx.result(gson.toJson(resp));
        });

        app.get("/messages/disliked/list", ctx -> {
            ctx.contentType("application/json");

            String googleId = ctx.queryParam("googleId");

            if (googleId == null) {
                ctx.result(gson.toJson(new StructuredResponse("error", "missing googleId", null)));
                return;
            }

            System.out.println("GET /messages/disliked/list?googleId=" + googleId);

            List<Integer> dislikedPosts = db.getDislikedPostIds(googleId);

            StructuredResponse resp = new StructuredResponse("ok", null, dislikedPosts);
            ctx.result(gson.toJson(resp));
        });

        ///////// comments ////////////////
        // post comments - supports both JSON and multipart form-data (with file upload)
        app.post("/posts/{id}/comment", ctx -> {
            ctx.contentType("application/json");
            int postId = Integer.parseInt(ctx.pathParam("id"));

            String googleId;
            String content;
            String link = null;    // for regular hyperlinks (mLink)
            Long fileId = null;    // for uploaded file ID (mFileId - foreign key to Files table)

            // Check if request is multipart (file upload) or JSON
            String contentType = ctx.header("Content-Type");
            boolean isMultipart = contentType != null && contentType.contains("multipart/form-data");

            if (isMultipart) {
                // Handle multipart form-data with optional file
                googleId = ctx.formParam("googleId");
                content = ctx.formParam("content");

                // Check for uploaded file
                UploadedFile uploadedFile = ctx.uploadedFile("file");
                if (uploadedFile != null) {
                    // Validate file size
                    if (uploadedFile.size() > MAX_FILE_SIZE) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File size exceeds 10MB limit", null)));
                        return;
                    }

                    // Validate MIME type
                    String mimeType = uploadedFile.contentType();
                    if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error",
                                "File type not allowed. Allowed types: PDF, PNG, JPG, GIF, DOC, DOCX", null)));
                        return;
                    }

                    try {
                        // Upload to Google Cloud Storage
                        CloudStorageService storageService = CloudStorageService.getInstance();
                        FileMetadata metadata = storageService.uploadFile(
                                uploadedFile.content(),
                                uploadedFile.filename(),
                                mimeType
                        );
                        String driveFileUrl = metadata.webViewLink();
                        System.out.println("File uploaded to GCS: " + metadata.fileName() + " -> " + driveFileUrl);

                        // Get user ID and insert into Files table
                        Integer userId = db.getUserIdByGoogleId(googleId);
                        if (userId != null) {
                            fileId = db.insertFile(driveFileUrl, userId.longValue());
                            System.out.println("File record created with ID: " + fileId);
                        } else {
                            System.err.println("Could not find user ID for googleId: " + googleId);
                        }
                    } catch (Exception e) {
                        System.err.println("File upload failed: " + e.getMessage());
                        ctx.status(500);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File upload failed: " + e.getMessage(), null)));
                        return;
                    }
                }
            } else {
                // Handle JSON request
                JsonObject json = gson.fromJson(ctx.body(), JsonObject.class);
                googleId = json.get("googleId").getAsString();
                content = json.get("content").getAsString();

                if (json.has("mLink") && !json.get("mLink").isJsonNull()) {
                    link = json.get("mLink").getAsString();
                }
            }

            // Validate required fields
            if (googleId == null || content == null) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "Missing required fields: googleId, content", null)));
                return;
            }

            int result = db.insertCommentWithGoogleId(postId, googleId, content, link, fileId);
            StructuredResponse resp = (result > 0)
                    ? new StructuredResponse("ok", "Comment added", null)
                    : new StructuredResponse("error", "Failed to add comment", null);

            ctx.result(gson.toJson(resp));
        });

        // get all comments
        app.get("/posts/{id}/comments", ctx -> {
            ctx.contentType("application/json");
            // final Gson gson = new Gson();
            int postId = Integer.parseInt(ctx.pathParam("id"));

            ArrayList<Database.CommentRowData> comments = db.selectCommentsByPost(postId);
            StructuredResponse resp = new StructuredResponse("ok", null, comments);

            ctx.result(gson.toJson(resp));
        });

        // Edit comment - supports both JSON and multipart form-data (with file upload)
        app.put("/comments/edit", ctx -> {
            ctx.contentType("application/json");

            int commentId;
            String content;
            String link = null;    // for regular hyperlinks (mLink) from JSON
            Long fileId = null;    // for uploaded file ID (mFileId - foreign key to Files table)

            // Check if request is multipart (file upload) or JSON
            String contentType = ctx.header("Content-Type");
            boolean isMultipart = contentType != null && contentType.contains("multipart/form-data");

            if (isMultipart) {
                // Handle multipart form-data with optional file
                String commentIdStr = ctx.formParam("commentId");
                if (commentIdStr == null) {
                    ctx.status(400);
                    ctx.result(gson.toJson(new StructuredResponse("error", "Missing commentId", null)));
                    return;
                }
                commentId = Integer.parseInt(commentIdStr);
                content = ctx.formParam("content");
                String googleId = ctx.formParam("googleId");

                // Check for uploaded file
                UploadedFile uploadedFile = ctx.uploadedFile("file");
                if (uploadedFile != null) {
                    // Validate googleId for file upload
                    if (googleId == null || googleId.isEmpty()) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "Missing googleId for file upload", null)));
                        return;
                    }

                    // Validate file size
                    if (uploadedFile.size() > MAX_FILE_SIZE) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File size exceeds 10MB limit", null)));
                        return;
                    }

                    // Validate MIME type
                    String mimeType = uploadedFile.contentType();
                    if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error",
                                "File type not allowed. Allowed types: PDF, PNG, JPG, GIF, DOC, DOCX", null)));
                        return;
                    }

                    try {
                        // Upload to Google Cloud Storage
                        CloudStorageService storageService = CloudStorageService.getInstance();
                        FileMetadata metadata = storageService.uploadFile(
                                uploadedFile.content(),
                                uploadedFile.filename(),
                                mimeType
                        );
                        String driveFileUrl = metadata.webViewLink();
                        System.out.println("File uploaded to GCS: " + metadata.fileName() + " -> " + driveFileUrl);

                        // Get user ID and insert into Files table
                        Integer userId = db.getUserIdByGoogleId(googleId);
                        if (userId != null) {
                            fileId = db.insertFile(driveFileUrl, userId.longValue());
                            System.out.println("File record created with ID: " + fileId);
                        } else {
                            System.err.println("Could not find user ID for googleId: " + googleId);
                            ctx.status(400);
                            ctx.result(gson.toJson(new StructuredResponse("error", "User not found", null)));
                            return;
                        }
                    } catch (Exception e) {
                        System.err.println("File upload failed: " + e.getMessage());
                        ctx.status(500);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File upload failed: " + e.getMessage(), null)));
                        return;
                    }
                }
            } else {
                // Handle JSON request
                JsonObject json = gson.fromJson(ctx.body(), JsonObject.class);
                commentId = json.get("commentId").getAsInt();
                content = json.get("content").getAsString();

                // mLink from JSON is for regular hyperlinks
                if (json.has("mLink") && !json.get("mLink").isJsonNull()) {
                    link = json.get("mLink").getAsString();
                }
            }

            int result = db.updateComment(commentId, content);

            // Update mLink if provided (regular hyperlinks from JSON)
            if (link != null && !link.isEmpty()) {
                db.updateCommentLink(commentId, link);
            }

            // Update mFileId if file was uploaded
            if (fileId != null) {
                db.updateCommentFileId(commentId, fileId);
            }

            StructuredResponse resp = (result > 0)
                    ? new StructuredResponse("ok", "Comment updated", null)
                    : new StructuredResponse("error", "Failed to update comment", null);

            ctx.result(gson.toJson(resp));
        });

        // GI and SO
        app.put("/users/profile", ctx -> {
            ctx.contentType("application/json");

            JsonObject json = gson.fromJson(ctx.body(), JsonObject.class);

            String googleId = json.get("googleId").getAsString();
            String gi = json.get("gi").getAsString();
            String so = json.get("so").getAsString();

            int result = db.updateUserProfile(googleId, gi, so);

            StructuredResponse resp = (result > 0)
                    ? new StructuredResponse("ok", "Profile updated", null)
                    : new StructuredResponse("error", "Failed to update profile", null);

            ctx.result(gson.toJson(resp));
        });

        // get user info
        app.get("/users/profile", ctx -> {
            ctx.contentType("application/json");

            String googleId = ctx.queryParam("googleId");
            if (googleId == null) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse(
                        "error", "Missing googleId", null)));
                return;
            }

            JsonObject userData = db.selectUserByGoogleId(googleId);

            if (userData == null) {
                ctx.status(404);
                ctx.result(gson.toJson(new StructuredResponse(
                        "error", "User not found", null)));
                return;
            }

            ctx.result(gson.toJson(new StructuredResponse(
                    "ok", "User profile fetched", userData)));
        });

        // Google OAuth Login
        app.post("/auth/google", ctx -> {
            ctx.contentType("application/json");

            String body = ctx.body();
            JsonObject json = gson.fromJson(body, JsonObject.class);
            String idTokenString = json.get("id_token").getAsString();

            var payload = GoogleAuthVerifier.verifyToken(idTokenString);
            StructuredResponse resp;

            if (payload == null) {
                resp = new StructuredResponse("error", "Invalid Google token", null);
                ctx.status(401);
            } else {
                String googleId = payload.getSubject();
                String email = payload.getEmail();
                String name = (String) payload.get("name");
                String picture = (String) payload.get("picture");

                // Save user to DB if new
                db.ensureUserExists(googleId, email, name, picture);

                // Pre-cache the session (googleId -> userId mapping) for backend scaling
                // This call will cache the result automatically
                Integer dbUserId = db.getUserIdByGoogleId(googleId);
                System.out.println("User authenticated and session cached: googleId=" + googleId + ", dbUserId=" + dbUserId);

                // Build data first, then pass to StructuredResponse
                JsonObject data = new JsonObject();
                data.addProperty("userId", googleId);
                data.addProperty("email", email);
                data.addProperty("name", name);
                data.addProperty("picture", picture);

                resp = new StructuredResponse("ok", "Authenticated", data);
            }

            ctx.result(gson.toJson(resp));
        });

        // File upload endpoint
        app.post("/upload", ctx -> {
            ctx.contentType("application/json");

            // Get the uploaded file
            UploadedFile uploadedFile = ctx.uploadedFile("file");
            if (uploadedFile == null) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "No file provided", null)));
                return;
            }

            // Get googleId from form data
            String googleId = ctx.formParam("googleId");
            if (googleId == null || googleId.isEmpty()) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "Missing googleId", null)));
                return;
            }

            // Validate file size
            if (uploadedFile.size() > MAX_FILE_SIZE) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "File size exceeds 10MB limit", null)));
                return;
            }

            // Validate MIME type
            String mimeType = uploadedFile.contentType();
            if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error",
                        "File type not allowed. Allowed types: PDF, PNG, JPG, GIF, DOC, DOCX", null)));
                return;
            }

            try {
                // Upload to Cloud Storage
                CloudStorageService storageService = CloudStorageService.getInstance();
                FileMetadata metadata = storageService.uploadFile(
                        uploadedFile.content(),
                        uploadedFile.filename(),
                        mimeType
                );

                System.out.println("File uploaded: " + metadata.fileName() + " (ID: " + metadata.fileId() + ")");

                ctx.result(gson.toJson(new StructuredResponse("ok", "File uploaded successfully", metadata)));

            } catch (Exception e) {
                System.err.println("File upload failed: " + e.getMessage());
                ctx.status(500);
                ctx.result(gson.toJson(new StructuredResponse("error", "Upload failed: " + e.getMessage(), null)));
            }
        });

        // File metadata/download endpoint
        app.get("/files/{fileId}", ctx -> {
            String fileId = ctx.pathParam("fileId");
            boolean download = "true".equals(ctx.queryParam("download"));

            MemcachierService cacheService = MemcachierService.getInstance();
            CloudStorageService storageService = CloudStorageService.getInstance();

            try {
                if (download) {
                    // Try to get from cache first
                    byte[] cachedContent = cacheService.getCachedFileContent(fileId);

                    if (cachedContent != null) {
                        System.out.println("Cache hit for file: " + fileId);
                        FileMetadata metadata = storageService.getFileMetadata(fileId);
                        ctx.contentType(metadata.mimeType());
                        ctx.header("Content-Disposition", "attachment; filename=\"" + metadata.fileName() + "\"");
                        ctx.result(cachedContent);
                    } else {
                        System.out.println("Cache miss for file: " + fileId);
                        // Download from Cloud Storage
                        byte[] content = storageService.downloadFileAsBytes(fileId);
                        FileMetadata metadata = storageService.getFileMetadata(fileId);

                        // Cache if small enough
                        cacheService.cacheFileContent(fileId, content);

                        ctx.contentType(metadata.mimeType());
                        ctx.header("Content-Disposition", "attachment; filename=\"" + metadata.fileName() + "\"");
                        ctx.result(content);
                    }
                } else {
                    // Return metadata only
                    ctx.contentType("application/json");
                    FileMetadata metadata = storageService.getFileMetadata(fileId);
                    ctx.result(gson.toJson(new StructuredResponse("ok", null, metadata)));
                }
            } catch (Exception e) {
                System.err.println("File retrieval failed: " + e.getMessage());
                ctx.contentType("application/json");
                ctx.status(404);
                ctx.result(gson.toJson(new StructuredResponse("error", "File not found: " + e.getMessage(), null)));
            }
        });

        // PUT route for updating a file's valid status
        app.put("/files/{fileId}/valid", ctx -> {
            ctx.contentType("application/json");

            long fileId = Long.parseLong(ctx.pathParam("fileId"));

            JsonObject json = gson.fromJson(ctx.body(), JsonObject.class);
            boolean valid = json.get("mValid").getAsBoolean();

            System.out.println("PUT /files/" + fileId + "/valid -> " + valid);

            int result = db.updateFileValid(fileId, valid);

            StructuredResponse resp = (result > 0)
                    ? new StructuredResponse("ok", "File valid status updated", null)
                    : new StructuredResponse("error", "Failed to update file valid status", null);

            ctx.result(gson.toJson(resp));
        });

        // PUT route for updating a post's file - supports multipart form-data
        app.put("/messages/{id}", ctx -> {
            ctx.contentType("application/json");
            int postId = Integer.parseInt(ctx.pathParam("id"));

            Long fileId = null;  // for uploaded file ID (mFileId - foreign key to Files table)
            String googleId = ctx.formParam("googleId");

            // Check if request is multipart (file upload)
            String contentType = ctx.header("Content-Type");
            boolean isMultipart = contentType != null && contentType.contains("multipart/form-data");

            if (isMultipart) {
                // Check for uploaded file
                UploadedFile uploadedFile = ctx.uploadedFile("file");
                if (uploadedFile != null) {
                    // Validate googleId for file upload
                    if (googleId == null || googleId.isEmpty()) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "Missing googleId for file upload", null)));
                        return;
                    }

                    // Validate file size
                    if (uploadedFile.size() > MAX_FILE_SIZE) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File size exceeds 10MB limit", null)));
                        return;
                    }

                    // Validate MIME type
                    String mimeType = uploadedFile.contentType();
                    if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
                        ctx.status(400);
                        ctx.result(gson.toJson(new StructuredResponse("error",
                                "File type not allowed. Allowed types: PDF, PNG, JPG, GIF, DOC, DOCX", null)));
                        return;
                    }

                    try {
                        // Upload to Google Cloud Storage
                        CloudStorageService storageService = CloudStorageService.getInstance();
                        FileMetadata metadata = storageService.uploadFile(
                                uploadedFile.content(),
                                uploadedFile.filename(),
                                mimeType
                        );
                        String driveFileUrl = metadata.webViewLink();
                        System.out.println("File uploaded to GCS: " + metadata.fileName() + " -> " + driveFileUrl);

                        // Get user ID and insert into Files table
                        Integer userId = db.getUserIdByGoogleId(googleId);
                        if (userId != null) {
                            fileId = db.insertFile(driveFileUrl, userId.longValue());
                            System.out.println("File record created with ID: " + fileId);
                        } else {
                            System.err.println("Could not find user ID for googleId: " + googleId);
                            ctx.status(400);
                            ctx.result(gson.toJson(new StructuredResponse("error", "User not found", null)));
                            return;
                        }
                    } catch (Exception e) {
                        System.err.println("File upload failed: " + e.getMessage());
                        ctx.status(500);
                        ctx.result(gson.toJson(new StructuredResponse("error", "File upload failed: " + e.getMessage(), null)));
                        return;
                    }
                }
            }

            if (fileId == null) {
                ctx.status(400);
                ctx.result(gson.toJson(new StructuredResponse("error", "No file provided", null)));
                return;
            }

            // Update mFileId field (not mLink)
            int result = db.updatePostFileId(postId, fileId);
            StructuredResponse resp = (result > 0)
                    ? new StructuredResponse("ok", "Post file updated", null)
                    : new StructuredResponse("error", "Failed to update post file", null);

            ctx.result(gson.toJson(resp));
        });

        // DELETE route for removing a row from the MockDataStore
        app.delete("/messages/{id}", ctx -> {
            // If we can't get an ID or can't parse the JSON, javalin sends a status 500
            int idx = Integer.parseInt(ctx.pathParam("id"));

            // NB: even on error, we return 200, but with a JSON object that describes the
            // error.
            ctx.status(200); // status 200 OK
            ctx.contentType("application/json"); // MIME type of JSON
            StructuredResponse resp = null;

            // NB: we won't concern ourselves too much with the quality of the
            // message sent on a successful delete
            int result = db.deleteRow(idx);
            if (result == -1) {
                resp = new StructuredResponse("error", "unable to delete row " + idx, null);
            } else {
                resp = new StructuredResponse("ok", null, "deleted row " + idx);
            }
            ctx.result(gson.toJson(resp)); // return JSON representation of response
        });
        // don't forget: nothing happens until we `start` the server
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        app.start(port);

    }

    private static void enableCORS(Javalin app, String origin, String methods, String headers) {
        System.out.println("!!! CAUTION: ~~~ ENABLING CORS ~~~ !!!");
        app.options("/*", ctx -> {
            String accessControlRequestHeaders = ctx.req().getHeader("Access-Control-Request-Headers");
            if (accessControlRequestHeaders != null) {
                ctx.res().setHeader("Access-Control-Allow-Headers", accessControlRequestHeaders);
            }

            String accessControlRequestMethod = ctx.req().getHeader("Access-Control-Request-Method");
            if (accessControlRequestMethod != null) {
                ctx.res().setHeader("Access-Control-Allow-Methods", accessControlRequestMethod);
            }
        });

        app.before(handler -> {
            handler.header("Access-Control-Allow-Origin", origin);
            handler.header("Access-Control-Request-Method", methods);
            handler.header("Access-Control-Allow-Headers", headers);
        });
    }
}
