package edu.lehigh.cse216.stat.admin;

// these imports allow us to connect to a database
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Timestamp;
// these imports are for interacting with a connected database
import java.sql.PreparedStatement;
import java.sql.ResultSet;
// standard imports like common data structures
import java.util.Map;
import java.util.ArrayList;

/**
 * Database has all our logic for connecting to and interacting with a database.
 */
public class Database {
    /**
     * RowData is like a struct in C: we use it to hold data, and we allow
     * direct access to its immutable fields. In the context of this Database,
     * RowData represents the data we'd see in a row.
     * 
     * We make RowData a static class of Database because we don't really want
     * to encourage users to think of RowData as being anything other than an
     * abstract representation of a row of the database. RowData and the
     * Database are tightly coupled: if one changes, the other should too.
     * 
     * @param mId       The unique ID of this row
     * @param mUserName The username stored in this row
     * @param mAdmin    Whether this user is an admin
     * @param mBanned   Whether this user is banned
     * @param mGoogleId The Google ID associated with this user
     * @param mEmail    The email associated with this user
     * @param mPicture  The profile picture URL associated with this user
     * @param mGI       The gender identity associated with this user
     * @param mSO       The sexual orientation associated with this user
     */
    public static record RowData(int mId, String mUserName, String mGoogleId, boolean mAdmin, boolean mBanned,
            String mEmail, String mPicture, String mGI, String mSO) {
    }
    public static record FileRowData(
        int mFileId,
        int mUserId,
        String mUserName,
        String mDriveFileId,
        Timestamp mLastAccessTime,
        boolean mValid
    ) {}

    /** Connection to db. An open connection if non-null, null otherwise */
    private Connection mConnection;

    ////////////////////////// CREATE TABLE //////////////////////////
    /** precompiled SQL statement for creating the table in our database */
    private PreparedStatement mCreateTable;
    /** the SQL for creating the table users in our database */
    private static final String SQL_CREATE_TABLE_USERS = "CREATE TABLE IF NOT EXISTS users (" +
            " \"mId\" BIGSERIAL PRIMARY KEY," +
            " \"mUserName\" VARCHAR(50) NOT NULL," +
            " \"mGoogleId\" TEXT NOT NULL," +
            " \"mAdmin\" BOOLEAN NOT NULL," +
            " \"mBanned\" BOOLEAN NOT NULL," +
            " \"mEmail\" TEXT NOT NULL," +
            " \"mPicture\" TEXT NOT NULL," +
            " \"mGI\" TEXT," +
            " \"mSO\" TEXT" +  
            ")";
    /** the SQL for creating the table posts in our database */
    private static final String SQL_CREATE_TABLE_POSTS = "CREATE TABLE IF NOT EXISTS posts (" +
            " \"id\" BIGSERIAL PRIMARY KEY," +
            " \"googleid\" TEXT NOT NULL," +
            " \"user\" TEXT NOT NULL," +
            " \"likeCount\" INT NOT NULL DEFAULT 0," +
            " \"disLikeCount\" INT NOT NULL DEFAULT 0," +
            " \"message\" VARCHAR(512) NOT NULL," +
            " \"timeStamp\" TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
            " \"banned\" BOOLEAN NOT NULL DEFAULT FALSE" +
            ")";
    /** the SQL for creating the table comments in our database */
    private static final String SQL_CREATE_TABLE_COMMENTS = "CREATE TABLE IF NOT EXISTS user_comments (" +
            " \"id\" BIGSERIAL PRIMARY KEY," +
            " \"postId\" BIGINT REFERENCES posts(id)," +
            " \"userId\" BIGINT REFERENCES users(\"mId\")," +
            " \"content\" TEXT NOT NULL," +
            " \"banned\" BOOLEAN NOT NULL DEFAULT FALSE" +
            ")";

    private static final String SQL_CREATE_TABLE_FILES =
            "CREATE TABLE IF NOT EXISTS files (" +
            " \"mFileId\" BIGSERIAL PRIMARY KEY," +
            " \"mUserId\" BIGINT NOT NULL REFERENCES users(\"mId\")," +
            " \"mDriveFileId\" TEXT NOT NULL," +
            " \"mLastAccessTime\" TIMESTAMP DEFAULT NOW()," +
            " \"mValid\" BOOLEAN DEFAULT TRUE" +
            ")";

    /**
     * safely performs mCreateTable =
     * mConnection.prepareStatement(SQL_CREATE_TABLE);
     * 
     * @param tableName The name of the table to create
     * @return true on success, false otherwise
     */
    private boolean init_mCreateTable(String tableName) {
        // return true on success, false otherwise
        try {
            // [Note: no "IF NOT EXISTS" or "IF EXISTS" checks on table
            // creation/deletion, so multiple executions will cause an exception] (old)
            // Update: this has since been fixed by adding "IF NOT EXISTS" to
            // SQL_CREATE_TABLEs
            switch (tableName.toLowerCase()) {
                case "users":
                    mCreateTable = mConnection.prepareStatement(SQL_CREATE_TABLE_USERS);
                    break;
                case "posts":
                    mCreateTable = mConnection.prepareStatement(SQL_CREATE_TABLE_POSTS);
                    break;
                case "comments":
                    mCreateTable = mConnection.prepareStatement(SQL_CREATE_TABLE_COMMENTS);
                    break;
                case "files":
                    mCreateTable = mConnection.prepareStatement(SQL_CREATE_TABLE_FILES);
                    break;
                default:
                    System.err.println("Error: invalid table name '" + tableName
                            + "'. Please use 'users', 'posts', 'comments', or 'files'.");
                    return false;
            }
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mCreateTable");
            System.err.println("Using SQL: " + tableName);
            e.printStackTrace();
            // this.disconnect(); // @TODO is disconnecting on exception what we want? -
            // probably unnecessary to disconnect from a failure to create a table
            return false;
        }
        return true;
    }

    /**
     * Create users. If it already exists, this will print an error
     * 
     * @param tableName The name of the table to create
     */
    void createTable(String tableName) {
        if (!init_mCreateTable(tableName)) {
            return;
        } // lazy init is just the default

        try {
            // Check if table already exists in the database
            DatabaseMetaData meta = mConnection.getMetaData();
            String table = "";
            if (tableName == "users") {
                table = "users";
            } else if (tableName == "posts") {
                table = "posts";
            } else if (tableName == "comments") {
                table = "user_comments";
            } else if (tableName == "files") {
                table = "files";
            }

            ResultSet rs = meta.getTables(null, null, table, new String[] { "TABLE" });
            if (rs.next()) {
                System.out.println("Table already exists.");
                rs.close();
                return;
            }
            rs.close();

            // If we reach here, the table does not exist — proceed with creation
            System.out.println("Database operation: createTable()");
            mCreateTable.execute();
            System.out.println("Table '" + table + "' created successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ////////////////////////// DROP TABLE (unnecessary)
    // //////////////////////////
    // /** ps to delete tables from the database */
    // private PreparedStatement mDropTable;
    // /** the SQL for mDropTable */
    // private static final String SQL_DROP_TABLE_TBLDATA = "DROP TABLE users";

    // /** safely performs mDropTable = mConnection.prepareStatement("DROP TABLE
    // users"); */
    // private boolean init_mDropTable(){
    // // return true on success, false otherwise
    // try {
    // mDropTable = mConnection.prepareStatement( SQL_DROP_TABLE_TBLDATA );
    // } catch (SQLException e) {
    // System.err.println("Error creating prepared statement: mDropTable");
    // System.err.println("Using SQL: " + SQL_DROP_TABLE_TBLDATA);
    // e.printStackTrace();
    // this.disconnect(); // @TODO is disconnecting on exception what we want?
    // return false;
    // }
    // return true;
    // }

    // /**
    // * Remove users from the database. If it does not exist, this will print
    // * an error.
    // */
    // void dropTable() {
    // if( mDropTable == null ) // not yet initialized, do lazy init
    // init_mDropTable(); // lazy init
    // try {
    // System.out.println( "Database operation: dropTable()" );
    // mDropTable.execute();
    // } catch (SQLException e) {
    // e.printStackTrace();
    // }
    // }

    // ////////////////////////// PREPOPULATE TABLE //////////////////////////
    // Admin cannot insert new posts or comments but we can simulate the data for
    // now
    /** ps to insert posts to prepopulate the table */
    private final static String SQL_INSERT_POSTS = "INSERT INTO posts (\"user\", \"googleId\", \"likeCount\", \"disLikeCount\", \"message\", \"banned\")"
            +
            "VALUES (?, ?, ?, ?, ?, ?);";
    /** ps to insert comments to prepopulate the table */
    private final static String SQL_INSERT_COMMENTS = "INSERT INTO user_comments (\"postId\", \"userId\", \"content\", \"banned\")"
            +
            "VALUES (?, ?, ?, ?);";

    private final static String SQL_INSERT_FILES = "INSERT INTO files (\"mUserId\", \"mDriveFileId\")"
            +
            "VALUES (?, ?);";

    /**
     * this function doesn't allow duplicate users but does allow duplicate posts
     * and comments which makes sense
     */
    void prepopulateTables() {
        System.out.println("Database operation: prepopulateTables()");
        // insert into users
        insertRow("alice123", "google123", false, false, "ali227@gmail.com",
                "https://tse1.mm.bing.net/th/id/OIP.tJYWuYRjm6yQ2yeZiYcYVQAAAA?rs=1&pid=ImgDetMain&o=7&rm=3", "Female", "Straight");
        insertRow("bob8008", "secureID", true, false, "bob227@gmail.com",
                "https://tse1.mm.bing.net/th/id/OIP.tJYWuYRjm6yQ2yeZiYcYVQAAAA?rs=1&pid=ImgDetMain&o=7&rm=3", "Male", "Non-Binary");
        insertRow("charlie789", "asbahdbshdsjaddhsdhj", false, true, "555@gmail.com",
                "https://tse1.mm.bing.net/th/id/OIP.tJYWuYRjm6yQ2yeZiYcYVQAAAA?rs=1&pid=ImgDetMain&o=7&rm=3", "Agender", "Asexual");
        insertRow("dave423435", "adsadew#$%^&*", true, false, "SomeRando@gmail.com",
                "https://tse1.mm.bing.net/th/id/OIP.tJYWuYRjm6yQ2yeZiYcYVQAAAA?rs=1&pid=ImgDetMain&o=7&rm=3", "Bigender", "Bisexual");
        insertRow("eveMonster", "#$@$#%&^*^", false, false, "eveMonster@gmail.com",
                "https://tse1.mm.bing.net/th/id/OIP.tJYWuYRjm6yQ2yeZiYcYVQAAAA?rs=1&pid=ImgDetMain&o=7&rm=3", "Non-Binary", "Pansexual");
        // insert posts
        try (PreparedStatement psPosts = mConnection.prepareStatement(SQL_INSERT_POSTS)) {
            psPosts.setString(1, "alice123");
            psPosts.setString(2, "google123");
            psPosts.setInt(3, 10);
            psPosts.setInt(4, 2);
            psPosts.setString(5, "Hello, this is my first post!");
            psPosts.setBoolean(6, false);
            psPosts.executeUpdate();

            psPosts.setString(1, "bob8008");
            psPosts.setString(2, "secureID");
            psPosts.setInt(3, 5);
            psPosts.setInt(4, 0);
            psPosts.setString(5, "Welcome to the forum!");
            psPosts.setBoolean(6, false);
            psPosts.executeUpdate();

            psPosts.setString(1, "charlie789");
            psPosts.setString(2, "asbahdbshdsjaddhsdhj");
            psPosts.setInt(3, 0);
            psPosts.setInt(4, 15);
            psPosts.setString(5, "This post is inappropriate.");
            psPosts.setBoolean(6, true);
            psPosts.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        // insert comments
        try (PreparedStatement psComments = mConnection.prepareStatement(SQL_INSERT_COMMENTS)) {
            psComments.setInt(1, 15); // postId
            psComments.setInt(2, 2); // userId
            psComments.setString(3, "Nice post, Alice!");
            psComments.setBoolean(4, false);
            psComments.executeUpdate();

            psComments.setInt(1, 16); // postId
            psComments.setInt(2, 1); // userId
            psComments.setString(3, "Thanks for the welcome, Bob!");
            psComments.setBoolean(4, false);
            psComments.executeUpdate();

            psComments.setInt(1, 17); // postId
            psComments.setInt(2, 3); // userId
            psComments.setString(3, "I agree with this post being inappropriate. You should ban yourself now");
            psComments.setBoolean(4, true);
            psComments.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // insert Files
        try (PreparedStatement psFiles = mConnection.prepareStatement(SQL_INSERT_FILES)) {
            psFiles.setInt(1, 1); // mUserId
            psFiles.setString(2, "firstDrive"); // mDriveFileId
            psFiles.executeUpdate();

            psFiles.setInt(1, 2); // mUserId
            psFiles.setString(2, "secondDrive"); // mDriveFileId
            psFiles.executeUpdate();


            psFiles.setInt(1, 3); // mUserId
            psFiles.setString(2, "thirdDrive"); // mDriveFileId
            psFiles.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    ////////////////////////// INSERT //////////////////////////
    /**
     * ps to insert into tbldata a new row with next auto-gen id and the four given
     * values
     */
    private PreparedStatement mInsertOne;
    /** the SQL for mInsertOne */
    private static final String SQL_INSERT_ONE_USERS = "INSERT INTO users" +
            " VALUES (default, ?, ?, ?, ?, ?, ?, ?, ?);";

    /**
     * safely performs mInsertOne = mConnection.prepareStatement("INSERT INTO users
     * VALUES (default, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
     */
    private boolean init_mInsertOne() {
        // return true on success, false otherwise
        try {
            mInsertOne = mConnection.prepareStatement(SQL_INSERT_ONE_USERS);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mInsertOne");
            System.err.println("Using SQL: " + SQL_INSERT_ONE_USERS);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Insert a row into the database
     * 
     * @param username The username for this new row
     * @param googleId The Google ID for this new row
     * @param admin    Whether this user is an admin
     * @param banned   Whether this user is banned
     * @param email    The email for this new row
     * @param picture  The profile picture URL for this new row
     * @param gi       The gender identity for this new row
     * @param so       The sexual orientation for this new row
     * @return The number of rows that were inserted
     */
    int insertRow(String username, String googleId, boolean admin, boolean banned, String email, String picture, String gi, String so) {
        if (mInsertOne == null) // not yet initialized, do lazy init
            init_mInsertOne(); // lazy init
        int count = 0;
        try {
            System.out.println("Database operation: insertRow(String, String, boolean, boolean, String, String, String, String)");

            mInsertOne.setString(1, username);
            mInsertOne.setBoolean(2, admin);
            mInsertOne.setBoolean(3, banned);
            mInsertOne.setString(4, googleId);
            mInsertOne.setString(5, email);
            mInsertOne.setString(6, picture);
            mInsertOne.setString(7, gi);
            mInsertOne.setString(8, so);
            count += mInsertOne.executeUpdate();
        } catch (SQLException e) {
            // Check for duplicate violation (PostgreSQL / SQLite / MySQL all have a code
            // for this)
            if (e.getSQLState() != null && (e.getSQLState().equals("23505") || e.getMessage().contains("UNIQUE"))) {
                System.err.println("User '" + username + "' already exists — skipping insert.");
            } else {
                System.err.println("SQL Error while inserting user: " + username);
                e.printStackTrace();
            }
        }
        return count;
    }

    ////////////////////////// UPDATE BAN //////////////////////////
    /** ps to update ban status for specified row with given value */
    private PreparedStatement mUpdateBan;
    /** the SQL for mUpdateBan */
    private static final String SQL_UPDATE_BAN_USER = "UPDATE users" +
            " SET \"mBanned\" = ?" +
            " WHERE \"mId\" = ?" +
            " AND \"mAdmin\" = false"; // prevent changing ban status of admins

    /**
     * safely performs mUpdateOne = mConnection.prepareStatement("UPDATE users SET
     * \"mBanned\" = ? WHERE \"mId\" = ?");
     */
    private boolean init_mUpdateBan() {
        // return true on success, false otherwise
        try {
            mUpdateBan = mConnection.prepareStatement(SQL_UPDATE_BAN_USER);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mUpdateBan");
            System.err.println("Using SQL: " + SQL_UPDATE_BAN_USER);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Update whether the user has been banned or not
     * 
     * @param id       The id of the row to update
     * @param isBanned The new banned status (true/false) or (1/0)
     * @return The number of rows that were updated. -1 indicates an error.
     */
    int updateBan(int id, Boolean isBanned) {
        if (mUpdateBan == null) // not yet initialized, do lazy init
            init_mUpdateBan(); // lazy init
        int res = -1;
        try {
            System.out.println("Database operation: updateOne(int id, Boolean isBanned)");
            mUpdateBan.setBoolean(1, isBanned);
            mUpdateBan.setInt(2, id);
            res = mUpdateBan.executeUpdate();

            // If no rows were updated, check if the user is admin
            if (res == 0) {
                try (PreparedStatement checkAdmin = mConnection.prepareStatement(
                        "SELECT \"mAdmin\" FROM users WHERE \"mId\" = ?")) {
                    checkAdmin.setInt(1, id);
                    try (ResultSet rs = checkAdmin.executeQuery()) {
                        if (rs.next() && rs.getBoolean("mAdmin")) {
                            return -2; // special code for admin
                        } else {
                            System.err.println("Error: No user found with id=" + id + ".");
                            return -1;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("SQL Error while updating ban status for id=" + id);
            e.printStackTrace();
            return -1;
        }
        return res; // 1 = success, -2 = admin, -1 = error
    }

    /**
     * Get the current ban status of a user
     * 
     * @param id The ID of the user
     * @return The ban status of the user, or null on error
     */
    Boolean getBanStatus(int id) {
        Boolean result = null;
        try (PreparedStatement stmt = mConnection.prepareStatement(
                "SELECT \"mBanned\" FROM users WHERE \"mId\" = ?")) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    result = rs.getBoolean("mBanned");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    ////////////////////////// BAN POSTS //////////////////////////
    /** ps for banning posts from the posts table */
    private PreparedStatement mBanPost;
    /** the SQL for mBanPost */
    private static final String SQL_BAN_POST = "UPDATE posts" +
            " SET banned = ?" +
            " WHERE id = ?";

    /** safely performs mBanPost = mConnection.prepareStatement(SQL_BAN_POST); */
    private boolean init_mBanPost() {
        // return true on success, false otherwise
        try {
            mBanPost = mConnection.prepareStatement(SQL_BAN_POST);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mBanPost");
            System.err.println("Using SQL: " + SQL_BAN_POST);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Ban or unban a post by ID
     * 
     * @param postID    The id of the post to ban/unban
     * @param banStatus true to ban, false to unban
     * @return The number of rows that were updated. -1 indicates an error.
     */
    int banPost(int postID, boolean banStatus) {
        if (mBanPost == null) // not yet initialized, do lazy init
            init_mBanPost(); // lazy init
        int res = -1;
        try {
            System.out.println("Database operation: banPost(int postID, boolean banStatus)");
            mBanPost.setBoolean(1, banStatus);
            mBanPost.setInt(2, postID);
            res = mBanPost.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return res;
    }

    /**
     * Get the current ban status of a post
     * 
     * @param postID The ID of the post
     * @return The ban status of the post, or null on error
     */
    Boolean getPostBanStatus(int postID) {
        Boolean result = null;
        try (PreparedStatement stmt = mConnection.prepareStatement(
                "SELECT banned FROM posts WHERE id = ?")) {
            stmt.setInt(1, postID);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    result = rs.getBoolean("banned");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }



    ////////////////////////// BAN FILES //////////////////////////
    private PreparedStatement mBanFile;
    /** the SQL for mBanFile */
    private static final String SQL_BAN_FILE = "UPDATE files" +
            " SET \"mValid\" = ?" +
            " WHERE \"mFileId\" = ?";

    private boolean init_mBanFile() {
        try {
            mBanFile = mConnection.prepareStatement(SQL_BAN_FILE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mBanFile");
            System.err.println("Using SQL: " + SQL_BAN_FILE);
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    int banFile(int fileID, boolean validStatus) {
        if (mBanFile == null)
            init_mBanFile();

        int res = -1;
        try {
            System.out.println("Database operation: banFile(int fileID, boolean validStatus)");
            mBanFile.setBoolean(1, validStatus);
            mBanFile.setInt(2, fileID);
            res = mBanFile.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return res;
    }

    Boolean getFileValidStatus(int fileID) {
        Boolean result = null;
        try (PreparedStatement stmt = mConnection.prepareStatement(
                "SELECT \"mValid\" FROM files WHERE \"mFileId\" = ?")) {
            stmt.setInt(1, fileID);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    result = rs.getBoolean("mValid");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }




    ////////////////////////// DELETE USER //////////////////////////
    /** ps for deleting a row from users */
    private PreparedStatement mDeleteOne;
    /** the SQL for mDeleteOne */
    private static final String SQL_DELETE_ONE = "DELETE FROM users" +
            " WHERE \"mId\" = ?";

    /**
     * safely performs mDeleteOne = mConnection.prepareStatement(SQL_DELETE_ONE);
     */
    private boolean init_mDeleteOne() {
        // return true on success, false otherwise
        try {
            mDeleteOne = mConnection.prepareStatement(SQL_DELETE_ONE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDeleteOne");
            System.err.println("Using SQL: " + SQL_DELETE_ONE);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Delete a row by ID
     * 
     * @param id The id of the row to delete
     * @return The number of rows that were deleted. -1 indicates an error.
     */
    int deleteRow(int id) {
        if (mDeleteOne == null) // not yet initialized, do lazy init
            init_mDeleteOne(); // lazy init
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


    ////////////////////////// DELETE FILE //////////////////////////
    // Delete by id
    private PreparedStatement mDeleteFile;
    private static final String SQL_DELETE_FILE =
            "DELETE FROM files WHERE \"mFileId\" = ?";

    private boolean init_mDeleteFile() {
        try {
            mDeleteFile = mConnection.prepareStatement(SQL_DELETE_FILE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mDeleteFile");
            System.err.println("Using SQL: " + SQL_DELETE_FILE);
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    int deleteFile(int fileId) {
        if (mDeleteFile == null)
            init_mDeleteFile();

        int res = -1;
        try {
            System.out.println("Database operation: deleteFile(int fileId)");
            mDeleteFile.setInt(1, fileId);
            res = mDeleteFile.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return res;
    }

    // Delete least recently accessed
    // Select the least recently accessed file (oldest timestamp)
    private PreparedStatement mSelectLeastRecentFile;
    private static final String SQL_SELECT_LEAST_RECENT_FILE =
            "SELECT \"mFileId\" FROM files " +
            "ORDER BY \"mLastAccessTime\" ASC " +
            "LIMIT 1";

    private boolean init_mSelectLeastRecentFile() {
        try {
            mSelectLeastRecentFile = mConnection.prepareStatement(SQL_SELECT_LEAST_RECENT_FILE);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectLeastRecentFile");
            System.err.println("Using SQL: " + SQL_SELECT_LEAST_RECENT_FILE);
            e.printStackTrace();
            this.disconnect();
            return false;
        }
        return true;
    }

    int deleteLeastRecentFile() {
        if (mSelectLeastRecentFile == null)
            init_mSelectLeastRecentFile();
        if (mDeleteFile == null)
            init_mDeleteFile();

        try {
            System.out.println("Database operation: deleteLeastRecentFile()");
            ResultSet rs = mSelectLeastRecentFile.executeQuery();

            if (!rs.next()) {
                rs.close();
                return -1;  // no files
            }

            int fileId = rs.getInt("mFileId");
            rs.close();

            // delete the file
            mDeleteFile.setInt(1, fileId);
            int res = mDeleteFile.executeUpdate();
            if (res > 0)
                System.out.println("  Deleted least recently accessed file: " + fileId);

            return res;

        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        }
    }





    ////////////////////////// SELECT ALL //////////////////////////
    /** ps to return all rows from users, but only the id and username columns */
    private PreparedStatement mSelectAll;
    /** the SQL for mSelectAll */
    private static final String SQL_SELECT_ALL_USERS = "SELECT \"mId\", \"mUserName\", \"mGoogleId\"" +
            " FROM users;";

    /**
     * safely performs mSelectAll = mConnection.prepareStatement("SELECT \"mId\",
     * \"mUserName\" FROM users");
     */
    private boolean init_mSelectAll() {
        // return true on success, false otherwise
        try {
            mSelectAll = mConnection.prepareStatement(SQL_SELECT_ALL_USERS);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectAll");
            System.err.println("Using SQL: " + SQL_SELECT_ALL_USERS);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Query the database for a list of all usernames and their IDs
     * 
     * @return All rows, as an ArrayList; note that admin and ban status are
     *         intentionally not returned
     */
    ArrayList<RowData> selectAll() {
        if (mSelectAll == null) // not yet initialized, do lazy init
            init_mSelectAll(); // lazy init
        ArrayList<RowData> res = new ArrayList<RowData>();
        try {
            System.out.println("Database operation: selectAll()");
            ResultSet rs = mSelectAll.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("mId");
                String username = rs.getString("mUserName");
                String googleId = rs.getString("mGoogleId");
                RowData data = new RowData(id, username, googleId, false, false, null, null, null, null);
                res.add(data);
            }
            rs.close(); // remember to close the result set
            return res;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static final String SQL_SELECT_ALL_FILES =
        "SELECT f.\"mFileId\", f.\"mUserId\", u.\"mUserName\", " +
        "       f.\"mDriveFileId\", f.\"mLastAccessTime\", f.\"mValid\" " +
        "FROM files f " +
        "JOIN users u ON f.\"mUserId\" = u.\"mId\""+
        "ORDER BY f.\"mFileId\" ASC;";

    private PreparedStatement mSelectAllFiles;

    private boolean init_mSelectAllFiles() {
        try {
            mSelectAllFiles = mConnection.prepareStatement(SQL_SELECT_ALL_FILES);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectAllFiles");
            System.err.println("Using SQL: " + SQL_SELECT_ALL_FILES);
            e.printStackTrace();
            return false;
        }
        return true;
    }

    ArrayList<FileRowData> selectAllFiles() {
        if (mSelectAllFiles == null) // lazy init
            init_mSelectAllFiles();

        ArrayList<FileRowData> res = new ArrayList<>();

        try {
            System.out.println("Database operation: selectAllFiles()");
            ResultSet rs = mSelectAllFiles.executeQuery();

            while (rs.next()) {
                int fileId = rs.getInt("mFileId");
                int userId = rs.getInt("mUserId");
                String userName = rs.getString("mUserName");
                String driveFileId = rs.getString("mDriveFileId");
                Timestamp lastAccess = rs.getTimestamp("mLastAccessTime");
                boolean valid = rs.getBoolean("mValid");

                FileRowData data = new FileRowData(
                        fileId,
                        userId,
                        userName,
                        driveFileId,
                        lastAccess,
                        valid
                );

                res.add(data);
            }

            rs.close();
            return res;

        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    ////////////////////////// SELECT ONE //////////////////////////
    /** ps to return row from users with matching id */
    private PreparedStatement mSelectOne;
    /** the SQL for mSelectOne */
    private static final String SQL_SELECT_ONE_USER = "SELECT *" +
            " FROM users" +
            " WHERE \"mId\"=? ;";

    /**
     * safely performs mSelectOne = mConnection.prepareStatement("SELECT * from
     * users WHERE \"mId\"=?");
     */
    private boolean init_mSelectOne() {
        // return true on success, false otherwise
        try {
            mSelectOne = mConnection.prepareStatement(SQL_SELECT_ONE_USER);
        } catch (SQLException e) {
            System.err.println("Error creating prepared statement: mSelectOne");
            System.err.println("Using SQL: " + SQL_SELECT_ONE_USER);
            e.printStackTrace();
            this.disconnect(); // @TODO is disconnecting on exception what we want?
            return false;
        }
        return true;
    }

    /**
     * Get all data for a specific row, by ID
     * 
     * @param id The id of the row being requested
     * @return The data for the requested row, or null if the ID was invalid
     */
    RowData selectOne(int row_id) {
        if (mSelectOne == null) // not yet initialized, do lazy init
            init_mSelectOne(); // lazy init
        RowData data = null;
        try {
            System.out.println("Database operation: selectOne(int)");
            mSelectOne.setInt(1, row_id);
            ResultSet rs = mSelectOne.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("mId");
                String username = rs.getString("mUserName");
                String googleId = rs.getString("mGoogleId");
                boolean admin = rs.getBoolean("mAdmin");
                boolean banned = rs.getBoolean("mBanned");
                String email = rs.getString("mEmail");
                String picture = rs.getString("mPicture");
                String gi = rs.getString("mGI");
                String so = rs.getString("mSO");
                data = new RowData(id, username, googleId, admin, banned, email, picture, gi, so);
            }
            rs.close(); // remember to close the result set
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return data;
    }

    ////////////////////////// CREATE VIEWS //////////////////////////
    /** SQL for creating useful views */
    private static final String SQL_CREATE_VIEW_ACTIVE_USERS = "CREATE OR REPLACE VIEW active_users AS " +
            "SELECT \"mId\", \"mGoogleId\", \"mUserName\", \"mEmail\", \"mPicture\" " +
            "FROM users " +
            "WHERE \"mBanned\" = false";

    private static final String SQL_CREATE_VIEW_ACTIVE_POSTS = "CREATE OR REPLACE VIEW active_posts AS " +
            "SELECT p.id, p.\"user\", p.\"googleId\", p.\"likeCount\", p.\"disLikeCount\", " +
            "       p.message, p.\"timeStamp\", u.\"mUserName\" " +
            "FROM posts p " +
            "LEFT JOIN users u ON p.\"user\" = u.\"mUserName\" " +
            "WHERE p.banned = false AND (u.\"mBanned\" = false OR u.\"mBanned\" IS NULL)";

    private static final String SQL_CREATE_VIEW_POST_STATS = "CREATE OR REPLACE VIEW post_stats AS " +
            "SELECT p.id, p.\"user\", p.message, " +
            "       p.\"likeCount\", p.\"disLikeCount\", " +
            "       (p.\"likeCount\" - p.\"disLikeCount\") as net_likes, " +
            "       p.\"timeStamp\", " +
            "       COUNT(DISTINCT c.id) as comment_count " +
            "FROM posts p " +
            "LEFT JOIN user_comments c ON p.id = c.\"postId\" AND c.banned = false " +
            "WHERE p.banned = false " +
            "GROUP BY p.id, p.\"user\", p.message, p.\"likeCount\", p.\"disLikeCount\", p.\"timeStamp\"";

    private static final String SQL_CREATE_VIEW_BANNED_CONTENT = "CREATE OR REPLACE VIEW banned_content AS " +
            "SELECT 'user' as content_type, \"mId\" as id, \"mUserName\" as name, \"mBanned\" as banned " +
            "FROM users " +
            "WHERE \"mBanned\" = true " +
            "UNION ALL " +
            "SELECT 'post' as content_type, id, \"user\" as name, banned " +
            "FROM posts " +
            "WHERE banned = true " +
            "UNION ALL " +
            "SELECT 'comment' as content_type, id, \"content\" as name, banned " +
            "FROM user_comments " +
            "WHERE banned = true";

    private static final String SQL_CREATE_VIEW_USER_ACTIVITY_SUMMARY = "CREATE OR REPLACE VIEW user_activity_summary AS "
            +
            "SELECT u.\"mId\", u.\"mUserName\", " +
            "       COUNT(DISTINCT p.id) as post_count, " +
            "       COUNT(DISTINCT c.id) as comment_count, " +
            "       COALESCE(SUM(p.\"likeCount\"), 0) as total_likes_received, " +
            "       u.\"mAdmin\", u.\"mBanned\" " +
            "FROM users u " +
            "LEFT JOIN posts p ON u.\"mUserName\" = p.\"user\" AND p.banned = false " +
            "LEFT JOIN user_comments c ON u.\"mId\" = c.\"userId\" AND c.banned = false " +
            "GROUP BY u.\"mId\", u.\"mUserName\", u.\"mAdmin\", u.\"mBanned\"";

    /**
     * Create all database views
     */
    void createViews() {
        System.out.println("Database operation: createViews()");

        String[] viewSQLs = {
                SQL_CREATE_VIEW_ACTIVE_USERS,
                SQL_CREATE_VIEW_ACTIVE_POSTS,
                SQL_CREATE_VIEW_POST_STATS,
                SQL_CREATE_VIEW_BANNED_CONTENT,
                SQL_CREATE_VIEW_USER_ACTIVITY_SUMMARY
        };

        String[] viewNames = {
                "active_users",
                "active_posts",
                "post_stats",
                "banned_content",
                "user_activity_summary"
        };

        for (int i = 0; i < viewSQLs.length; i++) {
            try (PreparedStatement stmt = mConnection.prepareStatement(viewSQLs[i])) {
                stmt.execute();
                System.out.println("  ✓ Created view: " + viewNames[i]);
            } catch (SQLException e) {
                System.err.println("  ✗ Error creating view " + viewNames[i] + ": " + e.getMessage());
            }
        }
    }

    /**
     * Drop all views (for cleanup/reset)
     */
    void dropViews() {
        System.out.println("Database operation: dropViews()");

        String[] viewNames = {
                "active_users",
                "active_posts",
                "post_stats",
                "banned_content",
                "user_activity_summary"
        };

        for (String viewName : viewNames) {
            try (PreparedStatement stmt = mConnection.prepareStatement(
                    "DROP VIEW IF EXISTS " + viewName)) {
                stmt.execute();
                System.out.println("  ✓ Dropped view: " + viewName);
            } catch (SQLException e) {
                System.err.println("  ✗ Error dropping view " + viewName + ": " + e.getMessage());
            }
        }
    }

    ////////////////////////// CONNECT & DISCONNECT //////////////////////////

    /**
     * Close the current connection to the database, if one exists.
     * 
     * NB: The connection will always be null after this call, even if an
     * error occurred during the closing operation.
     * 
     * @return true if the connection was cleanly closed, false otherwise
     */
    boolean disconnect() {
        if (mConnection != null) {
            // for this simple example, we disconnect from the db when done
            System.out.print("Disconnecting from database.");
            try {
                mConnection.close();
            } catch (SQLException e) {
                System.err.println("\n\tError: close() threw a SQLException");
                e.printStackTrace();
                mConnection = null; // set it to null rather than leave broken
                return false;
            }
            System.out.println(" ...  connection successfully closed");
            mConnection = null; // connection is gone, so null this out
            return true;
        }
        // else connection was already null
        System.err.print("Unable to close connection: Connection was null");
        return false;
    }

    /**
     * The Database constructor is private: we only create Database objects
     * through one or more static getDatabase() methods.
     */
    private Database() {
    }

    /**
     * Uses dbUri to create a connection to a database, and stores it in the
     * returned Database object
     * 
     * @param dbUri the connection string for the database
     * @return null upon connection failure, otherwise a valid Database with open
     *         connection
     */
    static Database getDatabase(String dbUri) {
        // Connect to the database or fail
        if (dbUri != null && dbUri.length() > 0) {
            // DATABASE_URI appears to be set
            Database returned_val = new Database();
            System.out.println("Attempting to use provided DATABASE_URI env var.");
            try {
                returned_val.mConnection = DriverManager.getConnection(dbUri);
                if (returned_val.mConnection == null) {
                    System.err.println("Error: DriverManager.getConnection() returned a null object");
                    return null; // we return null to indicate failure; callers should know this
                } else {
                    System.out.println(" ... successfully connected");
                }
            } catch (SQLException e) {
                System.err.println("Error: DriverManager.getConnection() threw a SQLException");
                e.printStackTrace();
                return null; // we return null to indicate failure; callers should know this
            }
            return returned_val; // the valid object with active connection
        }
        return null;
    }

    /**
     * Uses params to manually construct string for connecting to a database,
     * and stores it in the returned Database object
     * 
     * @param ip     not strictly an ip, can also be a host name
     * @param port   default tends to be 5432 or something like it
     * @param dbname generally should be non null
     * @param user   generally required
     * @param pass   generally required
     * @return null upon connection failure, otherwise a valid Database with open
     *         connection
     */
    static Database getDatabase(String ip, String port, String dbname, String user, String pass) {
        if (ip != null && port != null &&
                dbname != null &&
                user != null && pass != null) {
            // POSTGRES_* variables appear to be set
            Database returned_val = new Database();
            System.out.println("Attempting to use provided POSTGRES_{IP, PORT, USER, PASS, DBNAME} env var.");
            System.out.println("Connecting to " + ip + ":" + port);
            try {
                // Open a connection, fail if we cannot get one
                returned_val.mConnection = DriverManager
                        .getConnection("jdbc:postgresql://" + ip + ":" + port + "/" + dbname, user, pass);
                if (returned_val.mConnection == null) {
                    System.out.println("\n\tError: DriverManager.getConnection() returned a null object");
                    return null; // we return null to indicate failure; callers should know this
                } else {
                    System.out.println(" ... successfully connected");
                }
            } catch (SQLException e) {
                System.out.println("\n\tError: DriverManager.getConnection() threw a SQLException");
                e.printStackTrace();
                return null; // we return null to indicate failure; callers should know this
            }
            return returned_val; // the valid object with active connection
        }
        return null;
    }

    /**
     * Uses the presence of environment variables to invoke the correct
     * overloaded `getDatabase` method. Either DATABASE_URL should be set,
     * or the values of four other variables POSTGRES_{IP, PORT, USER, PASS,
     * DBNAME}.
     * 
     * @return a valid Database object with active connection on success, null
     *         otherwise
     */
    static Database getDatabase() {
        // get the Postgres configuration from environment variables;
        // you could name them almost anything
        Map<String, String> env = System.getenv();
        String ip = env.get("POSTGRES_IP");
        String port = env.get("POSTGRES_PORT");
        String user = env.get("POSTGRES_USER");
        String pass = env.get("POSTGRES_PASS");
        String dbname = env.get("POSTGRES_DBNAME");
        String dbUri = env.get("DATABASE_URI");

        System.out.printf("Using the following environment variables:%n%s%n", "-".repeat(45));
        System.out.printf("POSTGRES_IP=%s%n", ip);
        System.out.printf("POSTGRES_PORT=%s%n", port);
        System.out.printf("POSTGRES_USER=%s%n", user);
        System.out.printf("POSTGRES_PASS=%s%n", "omitted");
        System.out.printf("POSTGRES_DBNAME=%s%n", dbname);
        System.out.printf("DATABASE_URI=%s%n", dbUri);

        if (dbUri != null && dbUri.length() > 0) {
            return Database.getDatabase(dbUri);
        } else if (ip != null && port != null && dbname != null && user != null && pass != null) {
            return Database.getDatabase(ip, port, dbname, user, pass);
        }
        // else insufficient information to connect
        System.err.println("Insufficient information to connect to database.");
        return null;
    }
}
