import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

// No package declaration as per instructions

public class MainTest {

    // Test for getCourseType method
    @Test
    void testGetCourseType_DEL() {
        assertEquals("DEL", Main.getCourseType("CS", "CS"), "Should be DEL for matching departments.");
        assertEquals("DEL", Main.getCourseType("ME", "ME"), "Should be DEL for matching departments (ME).");
        assertEquals("DEL", Main.getCourseType("cs", "CS"), "Should be DEL for case-insensitive matching.");
    }

    @Test
    void testGetCourseType_OPEL() {
        assertEquals("OPEL", Main.getCourseType("CS", "Mathematics"), "Should be OPEL for non-matching departments.");
        assertEquals("OPEL", Main.getCourseType("ME", "CS"), "Should be OPEL for non-matching departments.");
        assertEquals("OPEL", Main.getCourseType("CS", "ME"), "Should be OPEL for non-matching departments.");
    }

    @Test
    void testGetCourseType_NullInputs() {
        assertEquals("OPEL", Main.getCourseType(null, "CS"), "Should be OPEL if student branch is null.");
        assertEquals("OPEL", Main.getCourseType("CS", null), "Should be OPEL if course department is null.");
        assertEquals("OPEL", Main.getCourseType(null, null), "Should be OPEL if both are null.");
    }

    // Test for checkCapacity method
    @Test
    void testCheckCapacity_Pass() {
        assertNull(Main.checkCapacity(25, 40), "Capacity should be available for 25/40.");
        assertNull(Main.checkCapacity(0, 1), "Capacity should be available for 0/1 (first student).");
    }

    @Test
    void testCheckCapacity_Fail_Full() {
        assertEquals("Course is full.", Main.checkCapacity(50, 50), "Capacity should be full when current equals max.");
        assertEquals("Course is full.", Main.checkCapacity(40, 40), "Capacity should be full when current equals max.");
    }

    @Test
    void testCheckCapacity_Fail_OverCapacity() {
        assertEquals("Course is full.", Main.checkCapacity(51, 50), "Should report full even if current exceeds max (edge case).");
    }

    // Test for checkPrerequisites method
    @Test
    void testCheckPrerequisites_Pass_NoPrereqs() {
        Set<String> completed = new HashSet<String>(Arrays.asList("CS101", "MAT101"));
        assertNull(Main.checkPrerequisites("none", completed), "No prerequisites ('none'), should pass.");
        assertNull(Main.checkPrerequisites("", completed), "Empty prerequisites, should pass.");
        assertNull(Main.checkPrerequisites(null, completed), "Null prerequisites, should pass.");
    }

    @Test
    void testCheckPrerequisites_Pass_AllMet() {
        Set<String> completed = new HashSet<String>(Arrays.asList("CS101", "CS102", "MAT101"));
        assertNull(Main.checkPrerequisites("CS101", completed), "Single prerequisite 'CS101' should be met.");
        assertNull(Main.checkPrerequisites("CS101,CS102", completed), "Multiple prerequisites 'CS101,CS102' should be met.");
        assertNull(Main.checkPrerequisites(" CS101 , CS102 ", completed), "Prerequisites with spaces should be handled and met.");
    }

    @Test
    void testCheckPrerequisites_Fail_MissingOne() {
        Set<String> completed = new HashSet<String>(Arrays.asList("CS101", "MAT101"));
        String expectedError = "Missing prerequisites: CS102";
        assertEquals(expectedError, Main.checkPrerequisites("CS101,CS102", completed), "Should report missing 'CS102'.");
    }

    @Test
    void testCheckPrerequisites_Fail_MissingMultiple() {
        Set<String> completed = new HashSet<String>(Collections.<String>emptySet()); // Empty set of completed courses
        String actualError = Main.checkPrerequisites("CS101,CS102", completed);
        // The order of missing prerequisites when split by comma is deterministic in the Main method.
        // Therefore, a precise assertEquals can be used instead of checking for containment.
        String expectedError = "Missing prerequisites: CS101, CS102"; 
        assertEquals(expectedError, actualError, "Both CS101 and CS102 should be mentioned as missing in the correct order.");
    }

    // Test for checkCreditLimit method
    @Test
    void testCheckCreditLimit_Pass() {
        assertNull(Main.checkCreditLimit(15, 3, 18), "Adding 3 credits to 15 (total 18) should not exceed 18.");
        assertNull(Main.checkCreditLimit(18, 0, 18), "Adding 0 credits to 18 should not exceed 18 (edge case).");
        assertNull(Main.checkCreditLimit(0, 18, 18), "Adding 18 credits to 0 (total 18) should not exceed 18.");
    }

    @Test
    void testCheckCreditLimit_Fail_ExceedsLimit() {
        String expectedError1 = "Adding this course would exceed your credit limit of 18. Current enrolled credits: 16, Course credits: 3";
        assertEquals(expectedError1, Main.checkCreditLimit(16, 3, 18), "Adding 3 credits to 16 (total 19) should exceed 18.");

        String expectedError2 = "Adding this course would exceed your credit limit of 18. Current enrolled credits: 18, Course credits: 1";
        assertEquals(expectedError2, Main.checkCreditLimit(18, 1, 18), "Adding 1 credit to 18 (total 19) should exceed 18.");

        String expectedError3 = "Adding this course would exceed your credit limit of 18. Current enrolled credits: 10, Course credits: 10";
        assertEquals(expectedError3, Main.checkCreditLimit(10, 10, 18), "Adding 10 credits to 10 (total 20) should exceed 18.");
    }

    @Test
    void testCheckCreditLimit_Fail_PositiveCreditsExceedingLimit() { // Renamed method for clarity
        // While not a realistic scenario for 'courseCredits', test for robustness.
        // The method performs a sum (current + course). If this sum exceeds the limit, it fails.
        // In this specific test, courseCredits is positive (5), resulting in a sum that exceeds the limit.
        String expectedError = "Adding this course would exceed your credit limit of 18. Current enrolled credits: 15, Course credits: 5";
        assertEquals(expectedError, Main.checkCreditLimit(15, 5, 18), "If sum exceeds limit, it should fail, regardless of component sign.");
    }
}
