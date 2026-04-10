package ffm_test;

import org.junit.jupiter.api.Test;

import gtsam.SharedNoiseModel;
import gtsam.Vector2;

public class SharedPtrTest {
    @Test
    void test0() throws Throwable {
        Vector2 sigmas = new Vector2(1, 1);
        SharedNoiseModel model = SharedNoiseModel.Sigmas(sigmas);
        System.out.printf("noise use count %d\n", model.use_count());
    }

}
