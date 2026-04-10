package ffm_test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import gtsam.Cal3DS2;
import gtsam.Key;
import gtsam.Marginals;
import gtsam.Matrix;
import gtsam.Matrix3;
import gtsam.Point2;
import gtsam.Point3;
import gtsam.Pose2;
import gtsam.Pose3;
import gtsam.Rot3;
import gtsam.SharedNoiseModel;
import gtsam.Vector;
import gtsam.Vector3;
import pose_estimator.Estimate;
import util.TestUtil;

public class EstimateAprilTagTest {

    /**
     * Test the smoothing factor.
     * 
     * @throws Throwable
     */
    @Test
    void test_apriltag_1() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        // upper left, this is from apriltag_calibrate_test.
        List<Point3> landmarks = List.of(
                new Point3(1, 0, 0),
                new Point3(1, 1, 1));
        List<Point2> measured = List.of(
                new Point2(200, 200),
                new Point2(0, 0));

        est.apriltag_for_smoothing_batch(
                landmarks,
                measured,
                0,
                new Pose3(
                        new Rot3(0, 0, 1,
                                -1, 0, 0,
                                0, -1, 0),
                        new Point3(0, 0, 0)),
                new Cal3DS2(
                        200.0, 200.0, 0.0, 200.0, 200.0, -0.2, 0.1));
        est.update();
        assertEquals(1, est.result_size());
        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-6);
        assertEquals(0, p0.y(), 1e-6);
        assertEquals(0, p0.theta(), 1e-6);
        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // maybe inverse correlation between y and theta
        // illustrates "aiming" as you move side to side?
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(
                        0.008, -0.008, 0.008,
                        -0.008, 0.008, -0.008,
                        0.008, -0.008, 0.008)),
                c0,
                0.001);
        Vector s0 = est.sigma_pose2(Key.X(0));
        // with one sight the resulting sigmas are tiny
        TestUtil.assertAllClose(
                new Vector(new double[] { 0.09, 0.09, 0.09 }),
                s0,
                0.01);

    }
}
