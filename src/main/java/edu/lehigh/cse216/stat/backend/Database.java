package edu.lehigh.cse216.stat.backend;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;

/**
 * The {@code Database} class provides methods to connect to a PostgreSQL
 * database
 * and perform CRUD operations on the {@code posts} table.
 */
public class Database {

    /**
     * Represents a single row in the {@code posts} table.
     *
     * @param mId        The unique ID of the post.
     * @param mUser      The username of the post author.
     * @param mLikeCount The number of likes the post has received.
     * @param mMessage   The text content of the post.
     * @param mTimeStamp The timestamp when the post was created.
     */
    public static record PostRowData(
            int mId,
            String mUser,
            int mLikeCount,
            int mDisLikeCount,
            String mMessage,
            String mTimeStamp,
            boolean mBanned,
            String mGoogleId,
            String mLink,
            String mFileId,
            Boolean mValid,
            String mDriveFileId) {
    }

    public static record CommentRowData(
            int id,
            int postId,
            int userId,
            String username,
            String googleId,
            String content,
            boolean banned,
            String mLink,
            String mFileId,
            String mDriveFileId) {
    }

    /** Active database connection */
    private Connection mConnection;

    // ---------- CREATE TABLE ----------
    private PreparedStatement mCreateTable;
    private static final String SQL_CREATE_TABLE = "CREATE TABLE posts (" +
            "id SERIAL PRIMARY KEY, " +
            "user VARCHAR(50) NOT NULL, " +
            "likeCount INT DEFAULT 0, " +
            "message TEXT NOT NULL, " +
            "timeStamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
            ");";

    /**
     * Initialize the {@code CREATE TABLE} prepared statement.
     *
     * @return true if successful, false otherwise
     */
    private boolean init_mCreateTable() {
        try {
            mCreateTable = mConnection.prepareStatement(SQL_CREATE_TABLE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mCreateTable");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /** Create the {@code posts} table in the database. */
    void createTable() {
        if (mCreateTable == null)
            init_mCreateTable();
        try {
            System.out.println("Database operation: createTable()");
            mCreateTable.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ---------- DROP TABLE ----------
    private PreparedStatement mDropTable;
    private static final String SQL_DROP_TABLE = "DROP TABLE IF EXISTS posts;";

    /**
     * Initialize the {@code DROP TABLE} prepared statement.
     *
     * @return true if successful, false otherwise
     */
    private boolean init_mDropTable() {
        try {
            mDropTable = mConnection.prepareStatement(SQL_DROP_TABLE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDropTable");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /** Drop the {@code posts} table from the database if it exists. */
    void dropTable() {
        if (mDropTable == null)
            init_mDropTable();
        try {
            System.out.println("Database operation: dropTable()");
            mDropTable.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ---------- INSERT ----------
    private PreparedStatement mInsertOne;
    private static final String SQL_INSERT_ONE = "INSERT INTO posts (id, \"user\", \"likeCount\", message, \"timeStamp\", \"googleId\", \"mLink\", \"mFileId\") "
            +
            "VALUES (DEFAULT, ?, DEFAULT, ?, DEFAULT, ?, ?, ?);";

    /**
     * Initialize the {@code INSERT} prepared statement.
     *
     * @return true if successful, false otherwise
     */
    private boolean init_mInsertOne() {
        try {
            mInsertOne = mConnection.prepareStatement(SQL_INSERT_ONE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertOne");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Insert a new post into the {@code posts} table.
     *
     * @param user    The username of the post author.
     * @param message The message text.
     * @param googleId The Google ID of the user.
     * @param mLink   Optional link in the post.
     * @param mFileId Optional file ID (foreign key to Files table).
     * @return The number of rows inserted (should be 1 on success).
     */
    int insertRow(String user, String message, String googleId, String mLink, Long mFileId) {
        if (mInsertOne == null)
            init_mInsertOne();
        int count = 0;
        try {
            System.out.println(
                    "→ insertRow(): user='" + user + "', googleId='" + googleId + "', message='" + message + "'");
            mInsertOne.setString(1, user);
            mInsertOne.setString(2, message);
            mInsertOne.setString(3, googleId);
            mInsertOne.setString(4, mLink);
            if (mFileId != null) {
                mInsertOne.setLong(5, mFileId);
            } else {
                mInsertOne.setNull(5, java.sql.Types.BIGINT);
            }

            count = mInsertOne.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return count;
    }

    // ---------- LIKE / UNLIKE ----------
    private static final String SQL_INCREMENT_LIKE = "UPDATE posts SET \"likeCount\" = \"likeCount\" + 1 WHERE id = ?;";
    private static final String SQL_DECREMENT_LIKE = "UPDATE posts SET \"likeCount\" = CASE WHEN \"likeCount\" > 0 THEN \"likeCount\" - 1 ELSE 0 END WHERE id = ?;";

    private PreparedStatement mIncrementLike;
    private PreparedStatement mDecrementLike;

    /**
     * Initialize increment-like prepared statement.
     * 
     * @return true if initialization was successful and false otherwise
     */
    private boolean init_mIncrementLike() {
        try {
            mIncrementLike = mConnection.prepareStatement(SQL_INCREMENT_LIKE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mIncrementLike");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Initialize decrement-like prepared statement.
     * 
     * @return true if initialization was successful and false otherwise
     */
    private boolean init_mDecrementLike() {
        try {
            mDecrementLike = mConnection.prepareStatement(SQL_DECREMENT_LIKE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDecrementLike");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Increment the like count for a given post.
     *
     * @param id Post ID.
     * @return Number of rows updated, or -1 if failed.
     */
    public int incrementLike(int id) {
        if (mIncrementLike == null)
            init_mIncrementLike();
        try {
            mIncrementLike.setInt(1, id);
            return mIncrementLike.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error incrementing likeCount: " + e.getMessage());
            return -1;
        }
    }

    /**
     * Decrement the like count for a given post (never below zero).
     *
     * @param id Post ID.
     * @return Number of rows updated, or -1 if failed.
     */
    public int decrementLike(int id) {
        if (mDecrementLike == null)
            init_mDecrementLike();
        try {
            mDecrementLike.setInt(1, id);
            return mDecrementLike.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error decrementing likeCount: " + e.getMessage());
            return -1;
        }
    }

    // adding and removing from user_post_likes
    private static final String SQL_INSERT_USER_POST_LIKE = "INSERT INTO user_post_likes (\"userId\", \"postId\", \"isLike\") "
            +
            "VALUES (?, ?, TRUE);";

    private static final String SQL_DELETE_USER_POST_LIKE = "DELETE FROM user_post_likes WHERE \"userId\" = ? AND \"postId\" = ?;";

    private PreparedStatement mInsertUserPostLike;
    private PreparedStatement mDeleteUserPostLike;

    /**
     * Initialize insert-user-post-like prepared statement.
     * 
     * @return true if initialization was successful and false otherwise
     */
    private boolean init_mInsertUserPostLike() {
        try {
            mInsertUserPostLike = mConnection.prepareStatement(SQL_INSERT_USER_POST_LIKE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertUserPostLike");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Initialize delete-user-post-like prepared statement.
     * 
     * @return true if initialization was successful and false otherwise
     */
    private boolean init_mDeleteUserPostLike() {
        try {
            mDeleteUserPostLike = mConnection.prepareStatement(SQL_DELETE_USER_POST_LIKE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDeleteUserPostLike");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * inserts the postId and userId of the person liking into the user_post_likes
     * table
     * 
     * @param postId   is the id of the post being liked
     * @param googleId is the google id of the user liking the post
     * @return true if like added successfully and false otherwise
     */
    public boolean likePost(int postId, String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);
        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return false;
        }

        if (mInsertUserPostLike == null && !init_mInsertUserPostLike())
            return false;

        try {
            mInsertUserPostLike.setInt(1, userId);
            mInsertUserPostLike.setInt(2, postId);

            int liked = mInsertUserPostLike.executeUpdate();
            // if (liked > 0) {
            // incrementLike(postId);
            // }
            return liked > 0;
        } catch (SQLException e) {
            System.err.println("Error inserting like: " + e.getMessage());
            return false;
        }
    }

    /**
     * deletes the postId and userId of the person liking into the user_post_likes
     * table
     * 
     * @param postId   is the id of the post being liked
     * @param googleId is the google id of the user liking the post
     * @return true if like deleted successfully and false otherwise
     */
    public boolean unlikePost(int postId, String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);
        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return false;
        }

        if (mDeleteUserPostLike == null && !init_mDeleteUserPostLike())
            return false;

        try {
            mDeleteUserPostLike.setInt(1, userId);
            mDeleteUserPostLike.setInt(2, postId);

            int removed = mDeleteUserPostLike.executeUpdate();
            // if (removed > 0) {
            // decrementLike(postId);
            // }
            return removed > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting like: " + e.getMessage());
            return false;
        }
    }

    private static final String SQL_SELECT_LIKED_POSTS = "SELECT \"postId\" FROM user_post_likes WHERE \"userId\" = ?;";

    private PreparedStatement mSelectLikedPosts;

    /**
     * Initializes the prepared statement used to select liked posts.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mSelectLikedPosts() {
        try {
            mSelectLikedPosts = mConnection.prepareStatement(SQL_SELECT_LIKED_POSTS);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectLikedPosts");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves a list of post IDs that the user (identified by a Google ID) has
     * liked.
     *
     * @param googleId the Google account ID associated with the user
     * @return a list of liked post IDs; an empty list if none are found or an error
     *         occurs
     */
    public List<Integer> getLikedPostIds(String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);

        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return new ArrayList<>();
        }

        if (mSelectLikedPosts == null && !init_mSelectLikedPosts())
            return new ArrayList<>();

        try {
            mSelectLikedPosts.setInt(1, userId);
            ResultSet rs = mSelectLikedPosts.executeQuery();

            List<Integer> postIds = new ArrayList<>();
            while (rs.next()) {
                postIds.add(rs.getInt("postId"));
            }

            return postIds;

        } catch (SQLException e) {
            System.err.println("Error fetching liked posts: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // ---------- DISLIKE / UNDISLIKE ----------
    private static final String SQL_INCREMENT_DISLIKE = "UPDATE posts SET \"disLikeCount\" = \"disLikeCount\" + 1 WHERE id = ?;";
    private static final String SQL_DECREMENT_DISLIKE = "UPDATE posts SET \"disLikeCount\" = CASE WHEN \"disLikeCount\" > 0 THEN \"disLikeCount\" - 1 ELSE 0 END WHERE id = ?;";

    private PreparedStatement mIncrementDislike;
    private PreparedStatement mDecrementDislike;

    /** Initialize increment-dislike prepared statement. */
    private boolean init_mIncrementDislike() {
        try {
            mIncrementDislike = mConnection.prepareStatement(SQL_INCREMENT_DISLIKE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mIncrementDislike");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Initialize decrement-dislike prepared statement.
     * 
     * @return true if initialization was successful and false otherwise
     */
    private boolean init_mDecrementDislike() {
        try {
            mDecrementDislike = mConnection.prepareStatement(SQL_DECREMENT_DISLIKE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDecrementDislike");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Increment the dislike count for a given post.
     *
     * @param id Post ID.
     * @return Number of rows updated, or -1 if failed.
     */
    public int incrementDislike(int id) {
        if (mIncrementDislike == null)
            init_mIncrementDislike();
        try {
            mIncrementDislike.setInt(1, id);
            return mIncrementDislike.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error incrementing dislikeCount: " + e.getMessage());
            return -1;
        }
    }

    /**
     * Decrement the dislike count for a given post (never below zero).
     *
     * @param id Post ID.
     * @return Number of rows updated, or -1 if failed.
     */
    public int decrementDislike(int id) {
        if (mDecrementDislike == null)
            init_mDecrementDislike();
        try {
            mDecrementDislike.setInt(1, id);
            return mDecrementDislike.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error decrementing dislikeCount: " + e.getMessage());
            return -1;
        }
    }

    // adding and removing from user_post_dislikes
    private static final String SQL_INSERT_USER_POST_DISLIKE = "INSERT INTO user_post_dislikes (\"userId\", \"postId\", \"isDislike\") "
            +
            "VALUES (?, ?, TRUE);";

    private static final String SQL_DELETE_USER_POST_DISLIKE = "DELETE FROM user_post_dislikes WHERE \"userId\" = ? AND \"postId\" = ?;";

    private PreparedStatement mInsertUserPostDislike;
    private PreparedStatement mDeleteUserPostDislike;

    /**
     * Initializes the prepared statement used to insert a user's post dislike.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mInsertUserPostDislike() {
        try {
            mInsertUserPostDislike = mConnection.prepareStatement(SQL_INSERT_USER_POST_DISLIKE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertUserPostDislike");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Initializes the prepared statement used to delete a user's post dislike.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mDeleteUserPostDislike() {
        try {
            mDeleteUserPostDislike = mConnection.prepareStatement(SQL_DELETE_USER_POST_DISLIKE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDeleteUserPostDislike");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Adds a dislike from a user (identified by Google ID) to a specific post.
     *
     * @param postId   the ID of the post being disliked
     * @param googleId the Google account ID of the user performing the action
     * @return true if the dislike was successfully recorded; false otherwise
     */
    public boolean dislikePost(int postId, String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);
        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return false;
        }

        if (mInsertUserPostDislike == null && !init_mInsertUserPostDislike())
            return false;

        try {
            mInsertUserPostDislike.setInt(1, userId);
            mInsertUserPostDislike.setInt(2, postId);

            int disliked = mInsertUserPostDislike.executeUpdate();
            return disliked > 0;
        } catch (SQLException e) {
            System.err.println("Error inserting dislike: " + e.getMessage());
            return false;
        }
    }

    /**
     * Removes a user's dislike from a specific post.
     *
     * @param postId   the ID of the post to remove the dislike from
     * @param googleId the Google account ID of the user performing the action
     * @return true if the dislike was successfully removed; false otherwise
     */
    public boolean undislikePost(int postId, String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);
        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return false;
        }

        if (mDeleteUserPostDislike == null && !init_mDeleteUserPostDislike())
            return false;

        try {
            mDeleteUserPostDislike.setInt(1, userId);
            mDeleteUserPostDislike.setInt(2, postId);

            int removed = mDeleteUserPostDislike.executeUpdate();
            return removed > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting dislike: " + e.getMessage());
            return false;
        }
    }

    private static final String SQL_SELECT_DISLIKED_POSTS = "SELECT \"postId\" FROM user_post_dislikes WHERE \"userId\" = ?;";

    private PreparedStatement mSelectDislikedPosts;

    /**
     * Initializes the prepared statement used to select posts that a user has
     * disliked.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mSelectDislikedPosts() {
        try {
            mSelectDislikedPosts = mConnection.prepareStatement(SQL_SELECT_DISLIKED_POSTS);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectDislikedPosts");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves a list of post IDs that a user (identified by Google ID) has
     * disliked.
     *
     * @param googleId the Google account ID associated with the user
     * @return a list of disliked post IDs; an empty list if none are found or if an
     *         error occurs
     */
    public List<Integer> getDislikedPostIds(String googleId) {
        Integer userId = getUserIdByGoogleId(googleId);

        if (userId == null) {
            System.err.println("No user found with googleId: " + googleId);
            return new ArrayList<>();
        }

        if (mSelectDislikedPosts == null && !init_mSelectDislikedPosts())
            return new ArrayList<>();

        try {
            mSelectDislikedPosts.setInt(1, userId);
            ResultSet rs = mSelectDislikedPosts.executeQuery();

            List<Integer> postIds = new ArrayList<>();
            while (rs.next()) {
                postIds.add(rs.getInt("postId"));
            }

            return postIds;

        } catch (SQLException e) {
            System.err.println("Error fetching disliked posts: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // ---------- COMMENTS ----------
    // Insert a comment
    private static final String SQL_INSERT_COMMENT = "INSERT INTO user_comments (\"postId\", \"userId\", content, banned, \"mLink\", \"mFileId\") VALUES (?, ?, ?, false, ?, ?);";

    private static final String SQL_GET_USER_ID_BY_GOOGLE = "SELECT \"mId\" FROM users WHERE \"mGoogleId\" = ?;";

    private PreparedStatement mGetUserIdByGoogle;

    /**
     * Initializes the prepared statement used to look up a user ID based on a
     * Google ID.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mGetUserIdByGoogle() {
        try {
            mGetUserIdByGoogle = mConnection.prepareStatement(SQL_GET_USER_ID_BY_GOOGLE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mGetUserIdByGoogle");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves the internal user ID associated with a given Google ID.
     *
     * @param googleId the Google account ID to search for
     * @return the user ID if found; {@code null} if no user exists or an error
     *         occurs
     */
    public Integer getUserIdByGoogleId(String googleId) {
        // Try to get from cache first
        MemcachierService cacheService = MemcachierService.getInstance();
        if (cacheService.isEnabled()) {
            Object cached = cacheService.getCachedSession(googleId);
            if (cached instanceof Integer) {
                System.out.println("Session cache hit for googleId: " + googleId);
                return (Integer) cached;
            }
        }

        // Cache miss - query database
        if (mGetUserIdByGoogle == null && !init_mGetUserIdByGoogle())
            return null;
        try {
            mGetUserIdByGoogle.setString(1, googleId);
            ResultSet rs = mGetUserIdByGoogle.executeQuery();

            if (rs.next()) {
                Integer userId = rs.getInt("mId");
                // Cache the result for future requests
                if (cacheService.isEnabled()) {
                    cacheService.cacheSession(googleId, userId);
                    System.out.println("Session cached for googleId: " + googleId + " -> userId: " + userId);
                }
                return userId;
            } else {
                return null; // user not found
            }
        } catch (SQLException e) {
            System.err.println("Error fetching userId by googleId: " + e.getMessage());
            return null;
        }
    }

    /**
     * Inserts a new comment on a post using the commenter's Google ID.
     *
     * @param postId   the ID of the post being commented on
     * @param googleId the Google account ID of the user submitting the comment
     * @param content  the text content of the comment
     * @param mLink    optional link in the comment
     * @param mFileId  optional file URL from cloud storage
     * @return the number of rows affected, or -1 if the insert fails
     */
    public int insertCommentWithGoogleId(int postId, String googleId, String content, String mLink, Long mFileId) {
        Integer userId = getUserIdByGoogleId(googleId);

        if (userId == null) {
            System.err.println("No user found for googleId: " + googleId);
            return -1;
        }

        return insertComment(postId, userId, content, mLink, mFileId);
    }

    private PreparedStatement mInsertComment;

    /**
     * Initializes the prepared statement used for inserting comments.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mInsertComment() {
        try {
            mInsertComment = mConnection.prepareStatement(SQL_INSERT_COMMENT);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertComment");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Inserts a new comment on a post for a given user.
     *
     * @param postId  the ID of the post being commented on
     * @param userId  the internal user ID of the commenter
     * @param content the text content of the comment
     * @param mLink   optional link in the comment
     * @param mFileId optional file URL from cloud storage
     * @return the number of rows affected, or -1 if the insert fails
     */
    public int insertComment(int postId, int userId, String content, String mLink, Long mFileId) {
        if (mInsertComment == null && !init_mInsertComment())
            return -1;
        try {
            mInsertComment.setInt(1, postId);
            mInsertComment.setInt(2, userId);
            mInsertComment.setString(3, content);
            mInsertComment.setString(4, mLink);
            if (mFileId != null) {
                mInsertComment.setLong(5, mFileId);
            } else {
                mInsertComment.setNull(5, java.sql.Types.BIGINT);
            }
            return mInsertComment.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error inserting comment: " + e.getMessage());
            return -1;
        }
    }

    // get all comments of a post
    private static final String SQL_SELECT_COMMENTS_BY_POST = "SELECT c.id, c.\"postId\", c.\"userId\", " +
            "u.\"mUserName\" AS username, " +
            "u.\"mGoogleId\" AS googleId, " +
            "c.content, c.banned, c.\"mLink\", c.\"mFileId\", f.\"mDriveFileId\" " +
            "FROM user_comments c " +
            "JOIN users u ON u.\"mId\" = c.\"userId\" " +
            "LEFT JOIN files f ON c.\"mFileId\" = f.\"mFileId\" " +
            "WHERE c.\"postId\" = ?;";

    private PreparedStatement mSelectCommentsByPost;

    /**
     * Initializes the prepared statement used to select comments for a specific
     * post.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mSelectCommentsByPost() {
        try {
            mSelectCommentsByPost = mConnection.prepareStatement(SQL_SELECT_COMMENTS_BY_POST);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectCommentsByPost");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves all comments associated with a specific post.
     *
     * @param postId the ID of the post whose comments should be retrieved
     * @return a list of {@link CommentRowData} objects representing each comment;
     *         an empty list if no comments exist or if an error occurs
     */
    public ArrayList<CommentRowData> selectCommentsByPost(int postId) {
        if (mSelectCommentsByPost == null && !init_mSelectCommentsByPost())
            return new ArrayList<>();

        ArrayList<CommentRowData> comments = new ArrayList<>();
        try {
            mSelectCommentsByPost.setInt(1, postId);
            ResultSet rs = mSelectCommentsByPost.executeQuery();
            while (rs.next()) {
                comments.add(new CommentRowData(
                        rs.getInt("id"),
                        rs.getInt("postId"),
                        rs.getInt("userId"),
                        rs.getString("username"),
                        rs.getString("googleId"),
                        rs.getString("content"),
                        rs.getBoolean("banned"),
                        rs.getString("mLink"),
                        rs.getString("mFileId"),
                        rs.getString("mDriveFileId")));
            }
            rs.close();
        } catch (SQLException e) {
            System.err.println("Error selecting comments: " + e.getMessage());
        }
        return comments;
    }

    // Edit a comment
    private static final String SQL_UPDATE_COMMENT = "UPDATE user_comments SET content = ? WHERE id = ?;";

    private PreparedStatement mUpdateComment;

    /**
     * Initializes the prepared statement used to update an existing comment.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mUpdateComment() {
        try {
            mUpdateComment = mConnection.prepareStatement(SQL_UPDATE_COMMENT);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateComment");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the content of a comment identified by its comment ID.
     *
     * @param commentId  the ID of the comment to be updated
     * @param newContent the new text content to replace the old comment
     * @return the number of rows affected; -1 if the update fails
     */
    public int updateComment(int commentId, String newContent) {
        if (mUpdateComment == null && !init_mUpdateComment())
            return -1;
        try {
            mUpdateComment.setString(1, newContent);
            mUpdateComment.setInt(2, commentId);
            return mUpdateComment.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating comment: " + e.getMessage());
            return -1;
        }
    }

    /**
     * Updates the link of a comment identified by its comment ID.
     *
     * @param commentId  the ID of the comment to be updated
     * @param newLink    the new link to replace the old comment
     * @return the number of rows affected; -1 if the update fails
     */
    private static final String SQL_UPDATE_COMMENT_LINK = "UPDATE user_comments SET \"mLink\" = ? WHERE id = ?;";

    private PreparedStatement mUpdateCommentLink;

    /**
     * Initializes the prepared statement used to update the link of a comment.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mUpdateCommentLink() {
        try {
            mUpdateCommentLink = mConnection.prepareStatement(SQL_UPDATE_COMMENT_LINK);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateCommentLink");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the link of a comment identified by its comment ID.
     *
     * @param commentId  the ID of the comment to be updated
     * @param newLink    the new link to replace the old comment
     * @return the number of rows affected; -1 if the update fails
     */
    public int updateCommentLink(int commentId, String newLink) {
        if (newLink == null || newLink.isEmpty()) {
            System.err.println("Cannot delete link - only edit allowed");
            return -1;
        }
        if (mUpdateCommentLink == null && !init_mUpdateCommentLink())
            return -1;
        try {
            mUpdateCommentLink.setString(1, newLink);
            mUpdateCommentLink.setInt(2, commentId);
            return mUpdateCommentLink.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating comment link: " + e.getMessage());
            return -1;
        }
    }

    // ---------- UPDATE COMMENT FILE ID ----------
    private static final String SQL_UPDATE_COMMENT_FILE_ID = "UPDATE user_comments SET \"mFileId\" = ? WHERE id = ?;";
    private PreparedStatement mUpdateCommentFileId;

    /**
     * Initializes the prepared statement used to update a comment's file ID.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mUpdateCommentFileId() {
        try {
            mUpdateCommentFileId = mConnection.prepareStatement(SQL_UPDATE_COMMENT_FILE_ID);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateCommentFileId");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the file ID (GCS URL) of a comment identified by its ID.
     *
     * @param commentId the ID of the comment to be updated
     * @param fileId    the new file URL from Google Cloud Storage
     * @return the number of rows affected; -1 if the update fails
     */
    public int updateCommentFileId(int commentId, long fileId) {
        if (mUpdateCommentFileId == null && !init_mUpdateCommentFileId())
            return -1;
        try {
            mUpdateCommentFileId.setLong(1, fileId);
            mUpdateCommentFileId.setInt(2, commentId);
            return mUpdateCommentFileId.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating comment file ID: " + e.getMessage());
            return -1;
        }
    }

    // GI and SO
    private static final String SQL_UPDATE_PROFILE = "UPDATE users SET \"mGI\" = ?, \"mSO\" = ? WHERE \"mGoogleId\" = ?;";

    /**
     * Updates a user's profile information, specifically gender identity and sexual
     * orientation,
     * based on their Google ID.
     *
     * @param googleId the Google account ID of the user whose profile will be
     *                 updated
     * @param gi       the new gender identity for the user
     * @param so       the new sexual orientation for the user
     * @return the number of rows affected by the update; -1 if the update fails
     */
    public int updateUserProfile(String googleId, String gi, String so) {
        try {
            PreparedStatement stmt = mConnection.prepareStatement(SQL_UPDATE_PROFILE);
            stmt.setString(1, gi);
            stmt.setString(2, so);
            stmt.setString(3, googleId);
            return stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating profile: " + e.getMessage());
            return -1;
        }
    }

    // getting user info with googleId
    private static final String SQL_SELECT_USER_BY_GOOGLE = "SELECT \"mUserName\", \"mEmail\", \"mPicture\", \"mGI\", \"mSO\", \"mBanned\" "
            +
            "FROM users WHERE \"mGoogleId\" = ?;";

    private PreparedStatement mSelectUserByGoogle;

    /**
     * Initializes the prepared statement used to select a user based on their
     * Google ID.
     *
     * @return true if the prepared statement was successfully created; false
     *         otherwise
     */
    private boolean init_mSelectUserByGoogle() {
        try {
            mSelectUserByGoogle = mConnection.prepareStatement(SQL_SELECT_USER_BY_GOOGLE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectUserByGoogle");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Retrieves a user's profile information based on their Google ID.
     *
     * @param googleId the Google account ID of the user to retrieve
     * @return a {@link JsonObject} containing the user's profile information:
     *         <ul>
     *         <li>username</li>
     *         <li>email</li>
     *         <li>picture</li>
     *         <li>genderIdentity</li>
     *         <li>sexualOrientation</li>
     *         <li>banned status</li>
     *         </ul>
     *         Returns {@code null} if the user is not found or an error occurs.
     */
    public JsonObject selectUserByGoogleId(String googleId) {
        if (mSelectUserByGoogle == null && !init_mSelectUserByGoogle())
            return null;

        try {
            mSelectUserByGoogle.setString(1, googleId);
            ResultSet rs = mSelectUserByGoogle.executeQuery();

            if (rs.next()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("username", rs.getString("mUserName"));
                obj.addProperty("email", rs.getString("mEmail"));
                obj.addProperty("picture", rs.getString("mPicture"));
                obj.addProperty("genderIdentity", rs.getString("mGI"));
                obj.addProperty("sexualOrientation", rs.getString("mSO"));
                obj.addProperty("banned", rs.getBoolean("mBanned"));
                return obj;
            }

            rs.close();
            return null;

        } catch (SQLException e) {
            System.err.println("Error selecting user: " + e.getMessage());
            return null;
        }
    }

    // Google OAuth
    private PreparedStatement mInsertUser, mCheckUser;

    /**
     * Ensures that a user exists in the database based on their Google ID.
     * This method checks if a user with the given Google ID already exists.
     * If not, it inserts a new user with the provided Google ID, email, name, and
     * profile picture.
     *
     * @param googleId the Google account ID of the user
     * @param email    the email address of the user
     * @param name     the display name of the user
     * @param picture  the URL of the user's profile picture
     */
    public void ensureUserExists(String googleId, String email, String name, String picture) {
        try {
            if (mCheckUser == null)
                mCheckUser = mConnection.prepareStatement("SELECT \"mId\" FROM users WHERE \"mGoogleId\" = ?");
            mCheckUser.setString(1, googleId);
            ResultSet rs = mCheckUser.executeQuery();
            if (!rs.next()) {
                if (mInsertUser == null)
                    mInsertUser = mConnection.prepareStatement(
                            "INSERT INTO users (\"mGoogleId\", \"mEmail\", \"mUserName\", \"mPicture\") VALUES (?, ?, ?, ?)");
                mInsertUser.setString(1, googleId);
                mInsertUser.setString(2, email);
                mInsertUser.setString(3, name);
                mInsertUser.setString(4, picture);
                mInsertUser.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ---------- UPDATE POST LINK ----------
    private static final String SQL_UPDATE_POST_LINK = "UPDATE posts SET \"mLink\" = ? WHERE id = ?;";
    private PreparedStatement mUpdatePostLink;

    /**
     * Initializes the prepared statement used to update a post's link.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mUpdatePostLink() {
        try {
            mUpdatePostLink = mConnection.prepareStatement(SQL_UPDATE_POST_LINK);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdatePostLink");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the link of a post identified by its ID.
     *
     * @param postId  the ID of the post to be updated
     * @param newLink the new link to set for the post
     * @return the number of rows affected; -1 if the update fails
     */
    public int updatePostLink(int postId, String newLink) {
        if (mUpdatePostLink == null && !init_mUpdatePostLink())
            return -1;
        try {
            mUpdatePostLink.setString(1, newLink);
            mUpdatePostLink.setInt(2, postId);
            return mUpdatePostLink.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating post link: " + e.getMessage());
            return -1;
        }
    }

    // ---------- UPDATE POST FILE ID ----------
    private static final String SQL_UPDATE_POST_FILE_ID = "UPDATE posts SET \"mFileId\" = ? WHERE id = ?;";
    private PreparedStatement mUpdatePostFileId;

    /**
     * Initializes the prepared statement used to update a post's file ID.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mUpdatePostFileId() {
        try {
            mUpdatePostFileId = mConnection.prepareStatement(SQL_UPDATE_POST_FILE_ID);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdatePostFileId");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the file ID (GCS URL) of a post identified by its ID.
     *
     * @param postId  the ID of the post to be updated
     * @param fileId  the new file URL from Google Cloud Storage
     * @return the number of rows affected; -1 if the update fails
     */
    public int updatePostFileId(int postId, long fileId) {
        if (mUpdatePostFileId == null && !init_mUpdatePostFileId())
            return -1;
        try {
            mUpdatePostFileId.setLong(1, fileId);
            mUpdatePostFileId.setInt(2, postId);
            return mUpdatePostFileId.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating post file ID: " + e.getMessage());
            return -1;
        }
    }

    // ---------- DELETE ----------
    private PreparedStatement mDeleteOne;
    private static final String SQL_DELETE_ONE = "DELETE FROM posts WHERE id = ?;";

    /** Initialize the {@code DELETE} prepared statement. */
    private boolean init_mDeleteOne() {
        try {
            mDeleteOne = mConnection.prepareStatement(SQL_DELETE_ONE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDeleteOne");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Delete a post by its ID.
     *
     * @param id Post ID.
     * @return Number of rows deleted, or -1 on error.
     */
    int deleteRow(int id) {
        if (mDeleteOne == null)
            init_mDeleteOne();
        int res = -1;
        try {
            System.out.println("Database operation: deleteRow(int)");
            mDeleteOne.setInt(1, id);
            res = mDeleteOne.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return res;
    }

    // ---------- SELECT ALL ----------
    private PreparedStatement mSelectAll;
    private static final String SQL_SELECT_ALL = "SELECT p.*, f.\"mValid\", f.\"mDriveFileId\" FROM posts p LEFT JOIN files f ON p.\"mFileId\" = f.\"mFileId\" WHERE p.banned=false;";

    /** Initialize the {@code SELECT ALL} prepared statement. */
    private boolean init_mSelectAll() {
        try {
            mSelectAll = mConnection.prepareStatement(SQL_SELECT_ALL);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectAll");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Retrieve all rows from the {@code posts} table.
     *
     * @return A list of {@link PostRowData} objects.
     */
    ArrayList<PostRowData> selectAll() {
        if (mSelectAll == null)
            init_mSelectAll();
        ArrayList<PostRowData> res = new ArrayList<>();
        try {
            System.out.println("Database operation: selectAll()");
            ResultSet rs = mSelectAll.executeQuery();
            while (rs.next()) {
                Boolean mValid = rs.getObject("mValid") != null ? rs.getBoolean("mValid") : null;
                res.add(new PostRowData(
                        rs.getInt("id"),
                        rs.getString("user"),
                        rs.getInt("likeCount"),
                        rs.getInt("disLikeCount"),
                        rs.getString("message"),
                        rs.getString("timeStamp"),
                        rs.getBoolean("banned"),
                        rs.getString("googleId"),
                        rs.getString("mLink"),
                        rs.getString("mFileId"),
                        mValid,
                        rs.getString("mDriveFileId")));
            }
            rs.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return res;
    }

    // ---------- SELECT ONE ----------
    private PreparedStatement mSelectOne;
    private static final String SQL_SELECT_ONE = "SELECT p.*, f.\"mValid\", f.\"mDriveFileId\" FROM posts p LEFT JOIN files f ON p.\"mFileId\" = f.\"mFileId\" WHERE p.id = ?;";

    /** Initialize the {@code SELECT ONE} prepared statement. */
    private boolean init_mSelectOne() {
        try {
            mSelectOne = mConnection.prepareStatement(SQL_SELECT_ONE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectOne");
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    /**
     * Retrieve a single post by ID.
     *
     * @param id Post ID.
     * @return A {@link PostRowData} object, or null if not found.
     */
    PostRowData selectOne(int id) {
        if (mSelectOne == null)
            init_mSelectOne();
        PostRowData data = null;
        try {
            System.out.println("Database operation: selectOne(int)");
            mSelectOne.setInt(1, id);
            ResultSet rs = mSelectOne.executeQuery();
            if (rs.next()) {
                Boolean mValid = rs.getObject("mValid") != null ? rs.getBoolean("mValid") : null;
                data = new PostRowData(
                        rs.getInt("id"),
                        rs.getString("user"),
                        rs.getInt("likeCount"),
                        rs.getInt("disLikeCount"),
                        rs.getString("message"),
                        rs.getString("timeStamp"),
                        rs.getBoolean("banned"),
                        rs.getString("googleId"),
                        rs.getString("mLink"),
                        rs.getString("mFileId"),
                        mValid,
                        rs.getString("mDriveFileId"));
            }
            rs.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    // ---------- INSERT FILE ----------
    private static final String SQL_INSERT_FILE = "INSERT INTO files (\"mDriveFileId\", \"mUserId\", \"mLastAccessTime\", \"mValid\") VALUES (?, ?, now(), true) RETURNING \"mFileId\";";
    private PreparedStatement mInsertFile;

    /**
     * Initializes the prepared statement used to insert a new file record.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mInsertFile() {
        try {
            mInsertFile = mConnection.prepareStatement(SQL_INSERT_FILE);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertFile");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Inserts a new file record into the Files table.
     *
     * @param driveFileId the GCS URL of the uploaded file
     * @param userId      the user ID who uploaded the file
     * @return the new file's mFileId (primary key), or -1 on error
     */
    public long insertFile(String driveFileId, long userId) {
        if (mInsertFile == null && !init_mInsertFile())
            return -1;
        try {
            mInsertFile.setString(1, driveFileId);
            mInsertFile.setLong(2, userId);
            ResultSet rs = mInsertFile.executeQuery();
            if (rs.next()) {
                long newId = rs.getLong("mFileId");
                rs.close();
                return newId;
            }
            rs.close();
            return -1;
        } catch (SQLException e) {
            System.err.println("Error inserting file: " + e.getMessage());
            e.printStackTrace();
            return -1;
        }
    }

    // ---------- FILE ACCESS TRACKING ----------
    private static final String SQL_UPDATE_FILE_ACCESS_TIME = "UPDATE files SET \"mLastAccessTime\" = now() WHERE \"mFileId\" = ?;";
    private PreparedStatement mUpdateFileAccessTime;

    /**
     * Initializes the prepared statement used to update a file's last access time.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mUpdateFileAccessTime() {
        try {
            mUpdateFileAccessTime = mConnection.prepareStatement(SQL_UPDATE_FILE_ACCESS_TIME);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateFileAccessTime");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the last access time for a file to the current timestamp.
     * This should be called whenever a file is retrieved/downloaded.
     *
     * @param fileId the ID of the file being accessed
     * @return the number of rows updated (1 if successful), or -1 on error
     */
    public int updateFileAccessTime(int fileId) {
        if (mUpdateFileAccessTime == null && !init_mUpdateFileAccessTime())
            return -1;
        try {
            mUpdateFileAccessTime.setInt(1, fileId);
            return mUpdateFileAccessTime.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating file access time: " + e.getMessage());
            return -1;
        }
    }

    // ---------- UPDATE FILE VALID ----------
    private static final String SQL_UPDATE_FILE_VALID = "UPDATE files SET \"mValid\" = ? WHERE \"mFileId\" = ?;";
    private PreparedStatement mUpdateFileValid;

    /**
     * Initializes the prepared statement used to update a file's valid status.
     *
     * @return true if the prepared statement was successfully created; false otherwise
     */
    private boolean init_mUpdateFileValid() {
        try {
            mUpdateFileValid = mConnection.prepareStatement(SQL_UPDATE_FILE_VALID);
            return true;
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateFileValid");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Updates the valid status of a file identified by its ID.
     *
     * @param fileId the ID of the file to be updated
     * @param valid  the new valid status for the file
     * @return the number of rows affected; -1 if the update fails
     */
    public int updateFileValid(long fileId, boolean valid) {
        if (mUpdateFileValid == null && !init_mUpdateFileValid())
            return -1;
        try {
            mUpdateFileValid.setBoolean(1, valid);
            mUpdateFileValid.setLong(2, fileId);
            return mUpdateFileValid.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating file valid status: " + e.getMessage());
            return -1;
        }
    }

    // ---------- CONNECT / DISCONNECT ----------
    /**
     * Close the current database connection.
     *
     * @return true if the connection was closed successfully, false otherwise.
     */
    boolean disconnect() {
        if (mConnection != null) {
            System.out.print("Disconnecting from database...");
            try {
                mConnection.close();
                System.out.println(" done.");
            } catch (SQLException e) {
                System.err.println("\n\tError: close() threw a SQLException");
                e.printStackTrace();
            }
            mConnection = null;
            return true;
        }
        System.err.println("Connection was null; nothing to close.");
        return false;
    }

    /** Private constructor to enforce use of factory methods. */
    private Database() {
    }

    /**
     * Create a {@code Database} object using a full database URI.
     *
     * @param dbUri Database connection URI.
     * @return A connected {@code Database} object or null on failure.
     */
    static Database getDatabase(String dbUri) {
        if (dbUri != null && dbUri.length() > 0) {
            Database db = new Database();
            try {
                db.mConnection = DriverManager.getConnection(dbUri);
                System.out.println("Connected to database successfully.");
            } catch (SQLException e) {
                System.err.println("Connection failed: " + e.getMessage());
                return null;
            }
            return db;
        }
        return null;
    }

    /**
     * Create a {@code Database} object using connection parameters.
     *
     * @param ip     Database host IP.
     * @param port   Database port.
     * @param dbname Database name.
     * @param user   Username.
     * @param pass   Password.
     * @return A connected {@code Database} object or null on failure.
     */
    static Database getDatabase(String ip, String port, String dbname, String user, String pass) {
        if (ip != null && port != null && dbname != null && user != null && pass != null) {
            Database db = new Database();
            try {
                db.mConnection = DriverManager.getConnection(
                        "jdbc:postgresql://" + ip + ":" + port + "/" + dbname, user, pass);
                System.out.println("Connected to database successfully.");
            } catch (SQLException e) {
                System.err.println("Connection failed: " + e.getMessage());
                return null;
            }
            return db;
        }
        return null;
    }

    /**
     * Create a {@code Database} object using environment variables.
     *
     * @return A connected {@code Database} object or null if insufficient data.
     */
    static Database getDatabase() {
        Map<String, String> env = System.getenv();
        String ip = env.get("POSTGRES_IP");
        String port = env.get("POSTGRES_PORT");
        String user = env.get("POSTGRES_USER");
        String pass = env.get("POSTGRES_PASS");
        String dbname = env.get("POSTGRES_DBNAME");
        String dbUri = env.get("DATABASE_URI");

        if (dbUri != null && !dbUri.isEmpty()) {
            return getDatabase(dbUri);
        } else if (ip != null && port != null && dbname != null && user != null && pass != null) {
            return getDatabase(ip, port, dbname, user, pass);
        }

        System.err.println("Insufficient information to connect to database.");
        return null;
    }
}
