package edu.lehigh.cse216.stat.admin;

import junit.framework.Test;
import junit.framework.TestCase;
import junit.framework.TestSuite;
import java.io.BufferedReader;
import java.io.StringReader;
import java.sql.Timestamp;

import edu.lehigh.cse216.stat.admin.App;
import edu.lehigh.cse216.stat.admin.Database;

/**
 * Unit test for App class includes: edge case testing
 */
public class MockTest extends TestCase {
    /**
     * Create the test case
     */
    public MockTest(String testName) {
        super(testName);
    }

    /**
     * @return the suite of tests being tested
     */
    public static Test suite() {
        return new TestSuite(MockTest.class);
    }

    // ============ PROMPT METHOD EDGE CASES ============

    /**
     * Test prompt with empty input (should continue looping)
     */
    public void testPromptEmptyInput() {
        String input = "\n\n*\n"; // two empty lines, then valid input
        BufferedReader in = new BufferedReader(new StringReader(input));

        char result = App.prompt(in);
        assertEquals('*', result);
    }

    /**
     * Test prompt with all valid options
     */
    public void testPromptAllValidOptions() {
        String[] validOptions = {"T", "P", "V", "X", "1", "*", "-", "!", "~", "q", "?"};
        
        for (String option : validOptions) {
            BufferedReader in = new BufferedReader(new StringReader(option + "\n"));

            char result = App.prompt(in);
            assertEquals(option.charAt(0), result);
        }
    }

    // ============ GETSTRING METHOD EDGE CASES ============

    /**
     * Test getString with empty input
     */
    public void testGetStringEmptyInput() {
        String input = "\n"; // empty input
        BufferedReader in = new BufferedReader(new StringReader(input));

        String result = App.getString(in, "Test prompt");
        assertEquals("", result);
    }

    // ============ GETINT METHOD EDGE CASES ============

    /**
     * Test getInt with negative number
     */
    public void testGetIntNegativeNumber() {
        String input = "-5\n"; // negative number
        BufferedReader in = new BufferedReader(new StringReader(input));

        int result = App.getInt(in, "Enter a positive integer");
        assertEquals(-5, result); 
    }

    // ============ ROWDATA METHOD EDGE CASES ============

    /**
     * Test rowData with null values (should still be allowed based on current implementation)
     */
    public void testRowDataWithNullValues() {
        try {
            Database.RowData row = new Database.RowData(1, null, null, false, false, null, null, null, null);
            assertNull(row.mUserName());
            assertNull(row.mGoogleId());
            assertEquals(1, row.mId());
        } catch (Exception e) {
            fail("RowData constructor should handle null values gracefully");
        }
    }

    /**
     * Test RowData with empty strings
     */
    public void testRowDataWithEmptyStrings() {
        Database.RowData row = new Database.RowData(1, "", "", false, false, "", "", "", "");
        assertEquals("", row.mUserName());
        assertEquals("", row.mGoogleId());
    }

    /**
     * Test RowData equality with different null scenarios
     */
    public void testRowDataEqualityEdgeCases() {
        Database.RowData row1 = new Database.RowData(1, null, "password", false, false, null, null, null, null);
        Database.RowData row2 = new Database.RowData(1, null, "password", false, false, null, null, null, null);
        Database.RowData row3 = new Database.RowData(1, "username", null, false, false, null, null, null, null);
        Database.RowData row4 = new Database.RowData(1, "username", null, false, false, null, null, null, null);

        assertEquals(row1, row2);
        assertEquals(row3, row4);
        assertFalse(row1.equals(row3));
    }

    // ============ ADDITIONAL EDGE CASES ============

    /**
     * Test that menu method doesn't throw exceptions
     */
    public void testMenuMethod() {
        try {
            App.menu();
            assertTrue(true); // if we get here, then no exception was thrown
        } catch (Exception e) {
            fail("Menu method should not throw exceptions: " + e.getMessage());
        }
    }

    /**
     * Test RowData with very long strings
     */
    public void testRowDataWithLongStrings() {
        String longUsername = "U".repeat(100);
        String longPassword = "P".repeat(500);

        Database.RowData row = new Database.RowData(1, longUsername, longPassword, false, false, null, null, null, null);
        assertEquals(longUsername, row.mUserName());
        assertEquals(longPassword, row.mGoogleId());
    }

    /**
     * Test boundary case for string length (empty and very long)
     */
    public void testGetStringBoundaryValues() {
        // Test empty string
        BufferedReader in1 = new BufferedReader(new StringReader("\n"));
        String result1 = App.getString(in1, "Test prompt");
        assertEquals("", result1);

        // Test very long string (boundary of what might be reasonable)
        String boundaryString = "X".repeat(10000);
        BufferedReader in2 = new BufferedReader(new StringReader(boundaryString + "\n"));
        String result2 = App.getString(in2, "Test prompt");
        assertEquals(boundaryString, result2);
    }

    /**
     * Test FileRowData ban/unban logic with updated record fields
     */
    public void testFileRowDataBanUnban() {
        Timestamp ts = Timestamp.valueOf("2025-01-01 12:00:00");

        // Create an unbanned file (mValid = true)
        Database.FileRowData file = new Database.FileRowData(
                10,            // mFileId
                3,             // mUserId
                "alice",       // mUserName
                "drive123",    // mDriveFileId
                ts,            // Timestamp
                true           // mValid (unbanned)
        );

        // Validate initial values
        assertEquals(10, file.mFileId());
        assertEquals(3, file.mUserId());
        assertEquals("alice", file.mUserName());
        assertEquals("drive123", file.mDriveFileId());
        assertEquals(ts, file.mLastAccessTime());
        assertTrue(file.mValid());

        // Simulate banning (mValid = false)
        Database.FileRowData banned = new Database.FileRowData(
                file.mFileId(),
                file.mUserId(),
                file.mUserName(),
                file.mDriveFileId(),
                file.mLastAccessTime(),
                false
        );

        assertFalse(banned.mValid());

        // Simulate unbanning (mValid = true)
        Database.FileRowData unbanned = new Database.FileRowData(
                file.mFileId(),
                file.mUserId(),
                file.mUserName(),
                file.mDriveFileId(),
                file.mLastAccessTime(),
                true
        );

        assertTrue(unbanned.mValid());
    }
}
