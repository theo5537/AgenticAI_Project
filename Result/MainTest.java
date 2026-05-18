import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MainTest {

    @Test
    void testGetCourseTypeDEL() {
        assertEquals("DEL", Main.getCourseType("CS", "CS"), "Should return DEL when branch matches department");
    }

    @Test
    void testGetCourseTypeOPEL() {
        assertEquals("OPEL", Main.getCourseType("CS", "Mathematics"), "Should return OPEL when branch does not match department");
    }

    @Test
    void testGetCourseTypeCaseInsensitive() {
        assertEquals("DEL", Main.getCourseType("cs", "CS"), "Should be case-insensitive and return DEL");
    }

    @Test
    void testCheckCapacityPassing() {
        assertTrue(Main.checkCapacity(50, 25), "Should return true when enrolled is less than capacity");
    }

    @Test
    void testCheckCapacityFailingAtBoundary() {
        assertFalse(Main.checkCapacity(50, 50), "Should return false when enrolled equals capacity");
    }

    @Test
    void testCheckCapacityFailingOverLimit() {
        assertFalse(Main.checkCapacity(50, 51), "Should return false when enrolled exceeds capacity");
    }

    @Test
    void testCheckCreditsPassing() {
        assertTrue(Main.checkCredits(12, 4), "Should return true when total credits (16) <= 18");
    }

    @Test
    void testCheckCreditsBoundary() {
        assertTrue(Main.checkCredits(14, 4), "Should return true when total credits exactly 18");
    }

    @Test
    void testCheckCreditsFailing() {
        assertFalse(Main.checkCredits(15, 4), "Should return false when total credits (19) > 18");
    }

    @Test
    void testGetMissingPrerequisitesPassingNone() {
        List<String> completed = Collections.emptyList();
        List<String> missing = Main.getMissingPrerequisites("none", completed);
        assertTrue(missing.isEmpty(), "Should return empty list for 'none' prerequisites");
    }

    @Test
    void testGetMissingPrerequisitesPassingMet() {
        List<String> completed = Arrays.asList("CS101", "MAT101");
        List<String> missing = Main.getMissingPrerequisites("CS101", completed);
        assertTrue(missing.isEmpty(), "Should return empty list when prerequisite is completed");
    }

    @Test
    void testGetMissingPrerequisitesFailing() {
        List<String> completed = Arrays.asList("CS101");
        List<String> missing = Main.getMissingPrerequisites("CS101, CS102", completed);
        assertEquals(1, missing.size(), "Should have one missing prerequisite");
        assertEquals("CS102", missing.get(0), "Missing prerequisite should be CS102");
    }

    @Test
    void testGetMissingPrerequisitesEmptyString() {
        List<String> completed = Collections.emptyList();
        List<String> missing = Main.getMissingPrerequisites("", completed);
        assertTrue(missing.isEmpty(), "Should return empty list for empty string prerequisites");
    }
}
