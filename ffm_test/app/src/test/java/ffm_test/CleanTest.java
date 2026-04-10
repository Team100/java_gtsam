package ffm_test;

import org.junit.jupiter.api.Test;

import gtsam.Point3;

public class CleanTest {
    @Test
    void testClean() throws Throwable {
        Point3 landmark = new Point3(1, 0, 0);
        landmark = null;
        System.gc();
    }
}
