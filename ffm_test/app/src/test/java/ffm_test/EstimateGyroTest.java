package ffm_test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import gtsam.Key;
import gtsam.Marginals;
import gtsam.Matrix;
import gtsam.Matrix3;
import gtsam.Pose2;
import gtsam.SharedNoiseModel;
import gtsam.Vector;
import gtsam.Vector3;
import pose_estimator.Estimate;
import util.TestUtil;

public class EstimateGyroTest {

    /** motionless  */
    @Test
    void test_gyro_0() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        est.gyro(0, 0);
        est.update();
        assertEquals(1, est.result_size());
        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-3);
        assertEquals(0, p0.y(), 1e-3);
        assertEquals(0, p0.theta(), 1e-5);
        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // print("c0", c0)
        // gyro noise is very low; cartesian noise is from the prior.
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.09, 0.00, 0.00,
                        0.00, 0.09, 0.00,
                        0.00, 0.00, 0.00)),

                c0,
                0.001);

        Vector s0 = est.sigma_pose2(Key.X(0));
        // print(s0)
        // gyro noise is very low; cartesian noise is from the prior.
        TestUtil.assertAllClose(new Vector(new double[] {
                0.3, 0.3, 0.001 }),
                s0,
                0.0001);
    }

    /** rotating  */
    @Test
    void test_gyro_1() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        est.gyro(0, 1);
        est.update();

        assertEquals(1, est.result_size());
        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-3);
        assertEquals(0, p0.y(), 1e-3);
        assertEquals(1, p0.theta(), 1e-3);

        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // print("c0", c0)
        // gyro noise is very low; cartesian noise is from the prior.
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.09, 0.00, 0.00,
                        0.00, 0.09, 0.00,
                        0.00, 0.00, 0.00)),
                c0,
                0.001);
        Vector s0 = est.sigma_pose2(Key.X(0));
        // print(s0)
        // gyro noise is very low; cartesian noise is from the prior.
        TestUtil.assertAllClose(new Vector(new double[] {
                0.3, 0.3, 0.001 }),
                s0,
                0.0001);
    }

}
