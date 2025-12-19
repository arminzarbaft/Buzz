package edu.lehigh.cse216.stat.admin;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;

/**
 * App is our basic admin app. For now, all it does is connect to the database
 * and then disconnect
 * @author whoever is admin for this phase
 */
public class App {
    private static final Database db = Database.getDatabase();
    private static final BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
    /**
     * Main entry point for the admin CLI application.
     *
     * Executes simple manual tests and then starts
     * the main command-line interface loop that allows administrators to
     * perform database operations such as creating/dropping tables.
     *
     * @param argv Command-line arguments
     */
    public static void main(String[] argv) {
        mainCliLoop(argv);
    }

    /**
     * Entry point for our admin command-line interface program.
     * 
     * Runs a loop that gets a request from the user and processes it
     * using our Database class.
     * 
     * @param argv Command-line options. Ignored by this program.
     */
    public static void mainCliLoop(String[] argv) {
        // Get a fully-configured connection to the database, or exit immediately
        if (db == null) {
            System.err.println("Unable to make database object, exiting.");
            System.exit(1);
        }

        // Start our basic command-line interpreter:
        while (true) {
            // Get the user's request, and do it
            //
            // NB: for better testability, each action should be a separate
            // function call
            char action = prompt(in);
            switch (action) {
                case '?':
                    menu();
                    break;
                case 'q':
                    db.disconnect();
                    return;
                case 'T':
                    String tableName = getString(in, "Enter the table name to create (users/posts/comments/files)");
                    db.createTable(tableName);
                    break;
                case 'P':
                    db.prepopulateTables();
                    break;
                case 'V':
                    db.createViews();
                    break;
                case 'X':
                    db.dropViews();
                    break;
                case '1':
                    int id = getInt(in, "Enter the user ID");
                    if (id == -1)
                        continue;
                    Database.RowData res = db.selectOne(id);
                    if (res != null) {
                        System.out.println("  [" + res.mId() + "] " + res.mUserName());
                        System.out.println("  --> Google ID: " + res.mGoogleId());
                        System.out.println("  --> Admin: " + res.mAdmin());
                        System.out.println("  --> Banned: " + res.mBanned());
                        System.out.println("  --> Email: " + res.mEmail());
                        System.out.println("  --> Picture URL: " + res.mPicture());
                        System.out.println("  --> Gender Identity: " + res.mGI());
                        System.out.println("  --> Sexual Orientation: " + res.mSO());
                    }
                    break;
                case '*':
                    ArrayList<Database.RowData> resAll = db.selectAll();
                    if (resAll == null)
                        continue;
                    System.out.println("  Current Database Contents");
                    System.out.println("  -------------------------");
                    System.out.printf("  [%-5s] %-25s %-30s%n", "ID", "Username", "Google ID");
                    System.out.println("  " + "-".repeat(62));
                    for (Database.RowData rd : resAll) {
                        String googleId = rd.mGoogleId() != null ? rd.mGoogleId() : "null";
                        System.out.printf("  [%-5d] %-25s %-30s%n", rd.mId(), rd.mUserName(), googleId);
                    }
                    break;
                case 'F':
                    ArrayList<Database.FileRowData> resFiles = db.selectAllFiles();
                    if (resFiles == null)
                        continue;

                    System.out.println("  Current Files Table Contents");
                    System.out.println("  ----------------------------");

                    System.out.printf("  [%-7s] %-25s %-105s %-25s %-7s%n",
                            "FileID", "UserName", "DriveFileID", "LastAccess", "Valid");

                    System.out.println("  " + "-".repeat(180));

                    for (Database.FileRowData fr : resFiles) {
                        String userName = fr.mUserName() != null ? fr.mUserName() : "null";
                        String driveFileId = fr.mDriveFileId() != null ? fr.mDriveFileId() : "null";
                        String lastAccess = (fr.mLastAccessTime() != null)
                                ? fr.mLastAccessTime().toString()
                                : "null";

                        System.out.printf("  [%-7d] %-25s %-105s %-25s %-7s%n",
                                fr.mFileId(),
                                userName,
                                driveFileId,
                                lastAccess,
                                fr.mValid());
                    }
                    break;
                case '-':
                    int delId = getInt(in, "Enter the user ID");
                    if (delId == -1)
                        continue;
                    int delRes = db.deleteRow(delId);
                    if (delRes == -1)
                        continue;
                    System.out.println("   User " + delId + " deleted");
                    break;
                case 'D':
                    int mode = getInt(in, "Delete (1) by fileId or (0) least recently used?");
                    if (mode == -1)
                        continue;

                    if (mode == 1) {
                        int fileId = getInt(in, "Enter the file ID");
                        if (fileId == -1)
                            continue;

                        int delRes2 = db.deleteFile(fileId);
                        if (delRes2 == -1)
                            continue;

                        System.out.println("  File " + fileId + " deleted.");
                    } 
                    else if (mode == 0) {
                        int delRes2 = db.deleteLeastRecentFile();
                        if (delRes2 == -1) {
                            System.out.println("  No files found or delete failed.");
                            continue;
                        }
                        System.out.println("  Least recently used file deleted.");
                    } 
                    else {
                        System.out.println("  Invalid option.");
                    }
                    break;

                case '!':
                    int postID = getInt(in, "Enter the post id");
                    if (postID == -1)
                        continue;
                    String banMessage = getString(in, "Are you sure you want to ban/unban this post? (true/false) or (1/0)");
                    boolean banStatus = banMessage.equalsIgnoreCase("true") || banMessage.equals("1");  
                    
                    Boolean currentPostStatus = db.getPostBanStatus(postID);
                    if (currentPostStatus == null) {
                        System.out.println("  Error: unable to find post or database issue.");
                        break;
                    }

                    if (currentPostStatus == banStatus) {
                        System.out.println("  No change: post " + postID + (currentPostStatus ? " is already banned." : " is already unbanned."));
                        break;
                    }
                    int banPostRes = db.banPost(postID, banStatus);
                    if (banPostRes == -1) {
                        continue;
                    }

                    if (banStatus) {
                        System.out.println("  Post " + postID + " has been banned.");
                    } else {
                        System.out.println("  Post " + postID + " has been unbanned.");
                    }
                    break;
                case '~':
                    int usrId = getInt(in, "Enter the user ID");
                    if (usrId == -1)
                        continue;
                    String newMessage = getString(in, "Would you like to ban/unban this user? (true/false) or (1/0)");
                    boolean newStatus = newMessage.equalsIgnoreCase("true") || newMessage.equals("1");
                
                    Boolean currentStatus = db.getBanStatus(usrId);
                    if (currentStatus == null) {
                        System.out.println("  Error: unable to find user or database issue.");
                        break;
                    }    

                    if (currentStatus == newStatus) {
                        System.out.println("  No change: user " + usrId + (currentStatus ? " is already banned." : " is already unbanned."));
                        break;
                    } 
                
                    int banRes = db.updateBan(usrId, newStatus);
                    if (banRes == -2) {
                        System.out.println("  Error: cannot ban admin user (id=" + usrId + ").");
                        break;
                    } else if (banRes == -1) {
                        continue;
                    }
                
                    if (newStatus) {
                        System.out.println("  User " + usrId + " has been banned.");
                    } else {
                        System.out.println("  User " + usrId + " has been unbanned.");
                    }
                    break;
                case 'B':   
                    int fileID = getInt(in, "Enter the file id");
                    if (fileID == -1)
                        continue;

                    String msg = getString(in, "Ban or unban? (true = unban, false = ban) or (1/0)");
                    boolean validStatus = msg.equalsIgnoreCase("true") || msg.equals("1");

                    Boolean currentFileStatus = db.getFileValidStatus(fileID);
                    if (currentFileStatus == null) {
                        System.out.println("  Error: unable to find file or database issue.");
                        break;
                    }

                    if (currentFileStatus == validStatus) {
                        System.out.println("  No change: file " + fileID +
                            (currentFileStatus ? " is already valid (unbanned)." : " is already banned."));
                        break;
                    }

                    int banFileRes = db.banFile(fileID, validStatus);
                    if (banFileRes == -1)
                        continue;

                    if (validStatus) {
                        System.out.println("  File " + fileID + " has been unbanned (valid = true).");
                    } else {
                        System.out.println("  File " + fileID + " has been banned (valid = false).");
                    }
                    break;
            }
        }
    }

    /**
     * Print the menu for our program
     */
    static void menu() {
        System.out.println("Main Menu");
        System.out.println("  [T] Create users/posts/comments/files");
        System.out.println("  [P] Prepopulate tables");
        System.out.println("  [V] Create views");
        System.out.println("  [X] Drop views");
        System.out.println("  [1] Query for a specific user");
        System.out.println("  [*] Query for all users");
        System.out.println("  [-] Delete a user");
        System.out.println("  [!] Ban/Unban a post");
        System.out.println("  [~] To Ban or Unban a user");
        System.out.println("  [F] Query for all files");
        System.out.println("  [B] Ban/Unban a file");
        System.out.println("  [D] Delete a file");
        System.out.println("  [q] Quit Program");
        System.out.println("  [?] Help (this message)");
    }

    /**
     * Ask the user to enter a menu option; repeat until we get a valid option
     * 
     * @param in A BufferedReader, for reading from the keyboard
     * 
     * @return The character corresponding to the chosen menu option
     */
    static char prompt(BufferedReader in) {
        // The valid actions:
        String actions = "TPVX1*FBD-!~q?";

        // We repeat until a valid single-character option is selected
        while (true) {
            System.out.print("[" + actions + "] :> ");
            String action;
            try {
                action = in.readLine();
            } catch (IOException e) {
                e.printStackTrace();
                continue;
            }
            if (action.length() != 1)
                continue;
            if (actions.contains(action)) {
                return action.charAt(0);
            }
            System.out.println("Invalid option - Displaying help menu now...");
            menu();
        }
    }

    /**
     * Ask the user to enter a String message
     * 
     * @param in      A BufferedReader, for reading from the keyboard
     * @param message A message to display when asking for input
     * 
     * @return The string that the user provided. May be "".
     */
    static String getString(BufferedReader in, String message) {
        String s;
        try {
            System.out.print(message + " :> ");
            s = in.readLine();
        } catch (IOException e) {
            e.printStackTrace();
            return "";
        }
        return s;
    }

    /**
     * Ask the user to enter an integer
     * 
     * @param in      A BufferedReader, for reading from the keyboard
     * @param message A message to display when asking for input
     * 
     * @return The integer that the user provided. On error, it will be -1
     */
    static int getInt(BufferedReader in, String message) {
        int i = -1;
        try {
            System.out.print(message + " :> ");
            i = Integer.parseInt(in.readLine());
        } catch (IOException e) {
            e.printStackTrace();
        } catch (NumberFormatException e) {
            System.err.println("  Error: invalid integer format");
            i = -1;
        }
        return i;
    }
}
