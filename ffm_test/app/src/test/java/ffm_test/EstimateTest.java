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

/**
 * See pose_estimator/estimate_test.py from 2024.
 * When you run this in vscode by clicking on the little icon on the left side,
 * it looks in the "app" subdirectory for the library.
 */
public class EstimateTest {
    /** Nothing bad happens if you don't have any factors. */
    @Test
    void testNoFactors() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(new Vector3(0.3, 0.3, 0.1));

        Estimate est = new Estimate(1e5);

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        est.add_state(1, new Pose2());
        est.update();
        assertEquals(2, est.result_size());

        Pose2 p0 = est.mean_pose2(Key.X(0));

        assertEquals(0, p0.x(), 1e-6);
        assertEquals(0, p0.y(), 1e-6);
        assertEquals(0, p0.theta(), 1e-6);

        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(
                        0.09, 0.00, 0.00, //
                        0.00, 0.09, 0.00, //
                        0.00, 0.00, 0.01)),
                c0, 0.001);
        Vector s0 = est.sigma_pose2(Key.X(0));

        // the prior sigma
        TestUtil.assertAllClose(
                new Vector(new double[] { 0.3, 0.3, 0.1 }),
                s0, 0.001);

        Pose2 p1 = est.mean_pose2(Key.X(1));
        assertEquals(0, p1.x());
        assertEquals(0, p1.y());
        assertEquals(0, p1.theta());
    }

    /**
     * Just one state and one prior factor.
     * 
     * @throws Throwable
     */
    @Test
    void testResult() throws Throwable {

        Estimate est = new Estimate(100000);
        est.init();

        est.add_state(0, new Pose2(0, 0, 0));
        // noise model is expressed as sigma
        est.prior(0,
                new Pose2(0, 0, 0),
                SharedNoiseModel.Sigmas(new Vector3(1, 2, 3)));
        est.update();

        Pose2 p = est.mean_pose2(Key.X(0));
        Marginals m = est.marginal_covariance();
        Matrix cov = m.marginalCovariance(Key.X(0));

        assertEquals(0, p.x(), 1e-6);
        assertEquals(0, p.y(), 1e-6);
        assertEquals(0, p.theta(), 1e-6);

        // print(cov)
        // variance is sigma squared
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(
                        1, 0, 0,
                        0, 4, 0,
                        0, 0, 9)),
                cov, 1e-6);

    }

    /**
     * One state but two different priors: the tighter prior "wins".
     * 
     * @throws Throwable
     */
    @Test
    void testMultiplePriors() throws Throwable {
        Estimate est = new Estimate(100000);
        est.init();

        est.add_state(0, new Pose2(0, 0, 0));
        // a very loose prior
        est.prior(
                0,
                new Pose2(0, 0, 0),
                SharedNoiseModel.Sigmas(new Vector3(10, 10, 10)));

        // a much tighter prior
        est.prior(
                0,
                new Pose2(0, 0, 0),
                SharedNoiseModel.Sigmas(new Vector3(1, 1, 1)));

        est.update();

        Pose2 p = est.mean_pose2(Key.X(0));
        Marginals m = est.marginal_covariance();
        Matrix cov = m.marginalCovariance(Key.X(0));

        assertEquals(0, p.x(), 1e-6);
        assertEquals(0, p.y(), 1e-6);
        assertEquals(0, p.theta(), 1e-6);

        // print(cov)
        // # note the resulting variance is *better* than either
        // # prior alone, because they're assumed to be independent.
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(
                        0.99, 0, 0,
                        0, 0.99, 0,
                        0, 0, 0.99)),
                cov, 1e-2);

    }

    @Test
    void test_Marginals() throws Throwable {
        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        // noise model is expressed as sigma
        SharedNoiseModel noise = SharedNoiseModel.Sigmas(new Vector3(1, 2, 3));
        est.prior(0, prior_mean, noise);

        est.update();

        Marginals m = est.marginal_covariance();
        Matrix cov = m.marginalCovariance(Key.X(0));

        // print(cov)
        // variance is sigma squared
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(
                        1, 0, 0,
                        0, 4, 0,
                        0, 0, 9)),
                cov,
                1e-6);

    }

}
