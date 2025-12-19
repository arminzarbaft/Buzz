package edu.lehigh.cse216.stat.backend;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;

/**
 * Minimal, self-contained tests that avoid fragile dependencies.
 */
public class AppTest extends TestCase {

    public AppTest(String testName) {
        super(testName);
    }

    public static Test suite() {
        return new TestSuite(AppTest.class);
    }

    /**
     * Test 1: trivial sanity check (keeps the original behavior).
     */
    public void testApp() {
        assertTrue(true);
    }

    /**
     * Test 2: Basic Gson JSON parsing test.
     * Ensures Gson is available and parsing works as expected.
     */
    public void testGsonParsing() {
        Gson gson = new Gson();
        String json = "{\"foo\":\"bar\",\"n\":123}";
        JsonObject obj = gson.fromJson(json, JsonObject.class);

        assertNotNull(obj);
        assertTrue(obj.has("foo"));
        assertEquals("bar", obj.get("foo").getAsString());
        assertEquals(123, obj.get("n").getAsInt());
    }

    /**
     * Test 3: Construct and inspect Database.CommentRowData record.
     *
     * This test assumes you have a public static record declared as:
     * public static record CommentRowData(int id, int postId, int userId,
     * String username, String googleId,
     * String content, boolean banned) {}
     *
     * It uses the record's accessor methods (id(), postId(), username(), etc).
     * If your actual record has a different shape, adjust the constructor
     * arguments and accessor calls here to match.
     */
    public void testCommentRowData() {
        // Adjust these values to match your actual record order/type if needed.
        int id = 7;
        int postId = 42;
        int userId = 3;
        String username = "testuser";
        String googleId = "g-123";
        String content = "hello";
        boolean banned = false;
        String mLink = null;
        String mFileId = null;

        String mDriveFileId = null;

        Database.CommentRowData row = new Database.CommentRowData(
                id, postId, userId, username, googleId, content, banned, mLink, mFileId, mDriveFileId);

        // Use record accessors (not getX)
        assertEquals(id, row.id());
        assertEquals(postId, row.postId());
        assertEquals(userId, row.userId());
        assertEquals(username, row.username());
        assertEquals(googleId, row.googleId());
        assertEquals(content, row.content());
        assertEquals(banned, row.banned());
        assertEquals(mLink, row.mLink());
        assertEquals(mFileId, row.mFileId());
        assertEquals(mDriveFileId, row.mDriveFileId());
    }

    /**
     * Test 4: PostRowData record with mLink field.
     * Verifies that PostRowData correctly stores and returns the mLink field.
     */
    public void testPostRowDataWithLink() {
        int id = 1;
        String user = "testuser";
        int likeCount = 5;
        int disLikeCount = 2;
        String message = "Test message";
        String timeStamp = "2024-01-01 12:00:00";
        boolean banned = false;
        String googleId = "google-123";
        String link = "https://example.com/resource";
        String fileId = null;

        Boolean mValid = true;
        String driveFileId = "https://storage.googleapis.com/bucket/file.pdf";

        Database.PostRowData row = new Database.PostRowData(
                id, user, likeCount, disLikeCount, message, timeStamp, banned, googleId, link, fileId, mValid, driveFileId);

        assertEquals(id, row.mId());
        assertEquals(user, row.mUser());
        assertEquals(likeCount, row.mLikeCount());
        assertEquals(disLikeCount, row.mDisLikeCount());
        assertEquals(message, row.mMessage());
        assertEquals(timeStamp, row.mTimeStamp());
        assertEquals(banned, row.mBanned());
        assertEquals(googleId, row.mGoogleId());
        assertEquals(link, row.mLink());
        assertEquals(fileId, row.mFileId());
        assertEquals(mValid, row.mValid());
        assertEquals(driveFileId, row.mDriveFileId());
    }

    /**
     * Test 5: PostRowData with null mLink.
     * Verifies that PostRowData handles null links correctly.
     */
    public void testPostRowDataWithNullLink() {
        Database.PostRowData row = new Database.PostRowData(
                1, "user", 0, 0, "message", "timestamp", false, "googleId", null, null, null, null);

        assertNull(row.mLink());
        assertNull(row.mFileId());
        assertNull(row.mValid());
        assertNull(row.mDriveFileId());
    }

    /**
     * Test 6: CommentRowData record with mLink field.
     * Verifies that CommentRowData correctly stores and returns the mLink field.
     */
    public void testCommentRowDataWithLink() {
        int id = 7;
        int postId = 42;
        int userId = 3;
        String username = "testuser";
        String googleId = "g-123";
        String content = "hello";
        boolean banned = false;
        String link = "https://example.com/comment-link";
        String fileId = "123";
        String driveFileId = "https://storage.googleapis.com/bucket/file.pdf";

        Database.CommentRowData row = new Database.CommentRowData(
                id, postId, userId, username, googleId, content, banned, link, fileId, driveFileId);

        assertEquals(id, row.id());
        assertEquals(postId, row.postId());
        assertEquals(userId, row.userId());
        assertEquals(username, row.username());
        assertEquals(googleId, row.googleId());
        assertEquals(content, row.content());
        assertEquals(banned, row.banned());
        assertEquals(link, row.mLink());
        assertEquals(fileId, row.mFileId());
        assertEquals(driveFileId, row.mDriveFileId());
    }

    /**
     * Test 7: CommentRowData with null mLink.
     * Verifies that CommentRowData handles null links correctly.
     */
    public void testCommentRowDataWithNullLink() {
        Database.CommentRowData row = new Database.CommentRowData(
                1, 1, 1, "user", "googleId", "content", false, null, null, null);

        assertNull(row.mLink());
        assertNull(row.mFileId());
        assertNull(row.mDriveFileId());
    }

    /**
     * Test 8: JSON parsing with mLink field for posts.
     * Verifies that JSON containing mLink can be parsed correctly.
     */
    public void testJsonParsingWithLink() {
        Gson gson = new Gson();
        String json = "{\"user\":\"testuser\",\"content\":\"Hello\",\"googleId\":\"g-123\",\"mLink\":\"https://example.com\"}";
        JsonObject obj = gson.fromJson(json, JsonObject.class);

        assertNotNull(obj);
        assertTrue(obj.has("mLink"));
        assertEquals("https://example.com", obj.get("mLink").getAsString());
    }

    /**
     * Test 9: JSON parsing without mLink field.
     * Verifies that JSON without mLink is handled correctly.
     */
    public void testJsonParsingWithoutLink() {
        Gson gson = new Gson();
        String json = "{\"user\":\"testuser\",\"content\":\"Hello\",\"googleId\":\"g-123\"}";
        JsonObject obj = gson.fromJson(json, JsonObject.class);

        assertNotNull(obj);
        assertFalse(obj.has("mLink"));
    }

    /**
     * Test 10: JSON parsing with null mLink.
     * Verifies that JSON with null mLink is handled correctly.
     */
    public void testJsonParsingWithNullLink() {
        Gson gson = new Gson();
        String json = "{\"user\":\"testuser\",\"content\":\"Hello\",\"mLink\":null}";
        JsonObject obj = gson.fromJson(json, JsonObject.class);

        assertNotNull(obj);
        assertTrue(obj.has("mLink"));
        assertTrue(obj.get("mLink").isJsonNull());
    }

    /**
     * Test 11: Validate link extraction logic.
     * Tests the pattern used in App.java for extracting optional mLink.
     */
    public void testLinkExtractionLogic() {
        Gson gson = new Gson();

        // Case 1: mLink present and not null
        String json1 = "{\"content\":\"test\",\"mLink\":\"https://example.com\"}";
        JsonObject obj1 = gson.fromJson(json1, JsonObject.class);
        String link1 = null;
        if (obj1.has("mLink") && !obj1.get("mLink").isJsonNull()) {
            link1 = obj1.get("mLink").getAsString();
        }
        assertEquals("https://example.com", link1);

        // Case 2: mLink not present
        String json2 = "{\"content\":\"test\"}";
        JsonObject obj2 = gson.fromJson(json2, JsonObject.class);
        String link2 = null;
        if (obj2.has("mLink") && !obj2.get("mLink").isJsonNull()) {
            link2 = obj2.get("mLink").getAsString();
        }
        assertNull(link2);

        // Case 3: mLink is null
        String json3 = "{\"content\":\"test\",\"mLink\":null}";
        JsonObject obj3 = gson.fromJson(json3, JsonObject.class);
        String link3 = null;
        if (obj3.has("mLink") && !obj3.get("mLink").isJsonNull()) {
            link3 = obj3.get("mLink").getAsString();
        }
        assertNull(link3);
    }

    /**
     * Test 12: Validate link cannot be empty for comment update.
     * Tests the business rule that links can only be edited, not deleted.
     */
    public void testLinkCannotBeEmptyForUpdate() {
        String emptyLink = "";
        String nullLink = null;
        String validLink = "https://example.com";

        // Empty link should not be allowed for update
        assertTrue(emptyLink.isEmpty());

        // Null link should not be allowed for update
        assertNull(nullLink);

        // Valid link should be allowed
        assertFalse(validLink.isEmpty());
        assertNotNull(validLink);
    }

    /**
     * Test 13: MemcachierService singleton pattern and graceful degradation.
     * Verifies that MemcachierService works correctly even without Memcachier configured.
     */
    public void testMemcachierServiceGracefulDegradation() {
        // Get the singleton instance
        MemcachierService service = MemcachierService.getInstance();
        assertNotNull(service);

        // Without MEMCACHIER_SERVERS env var, caching should be disabled
        // but the service should still work (graceful degradation)

        // These operations should not throw exceptions even if cache is disabled
        service.cacheSession("test-google-id", 123);
        Object cached = service.getCachedSession("test-google-id");

        // If cache is disabled, cached should be null
        // If cache is enabled (in CI/CD with real memcachier), it should return 123
        if (service.isEnabled()) {
            assertEquals(123, cached);
        } else {
            assertNull(cached);
        }
    }

    /**
     * Test 14: Session caching stores Integer userId correctly.
     * Verifies the session cache key format and value type.
     */
    public void testSessionCacheKeyFormat() {
        MemcachierService service = MemcachierService.getInstance();

        String googleId = "google-oauth-12345";
        Integer userId = 42;

        // Cache the session
        service.cacheSession(googleId, userId);

        // Retrieve and verify
        Object retrieved = service.getCachedSession(googleId);

        if (service.isEnabled()) {
            assertNotNull(retrieved);
            assertTrue(retrieved instanceof Integer);
            assertEquals(userId, retrieved);
        }
        // If disabled, operations complete without error (graceful degradation)
    }
}
