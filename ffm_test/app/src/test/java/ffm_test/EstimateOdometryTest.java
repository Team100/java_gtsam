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
import kinodynamics.Odometry;
import pose_estimator.Estimate;
import util.TestUtil;

/** See pose_estimator/estimate_odometry_test.py in all24 */
public class EstimateOdometryTest {

    @Test
    void test_odometry_0() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        // initial position at origin
        Estimate est = new Estimate(100000);
        est.init();

        // std dev of 1 cm and 0.5 deg
        SharedNoiseModel odometry_noise = SharedNoiseModel.Sigmas(
                new Vector3(0.01, 0.01, 0.01));

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        Odometry.SwerveModulePositions positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)));

        est.odometry(0, positions, odometry_noise);

        // drive straight ahead 0.1
        est.add_state(1, new Pose2());
        positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        0.1, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0.1, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0.1, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0.1, new Odometry.RotR2(1, 0)));

        est.odometry(1, positions, odometry_noise);

        est.update();

        assertEquals(2, est.result_size());

        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-6);
        assertEquals(0, p0.y(), 1e-6);
        assertEquals(0, p0.theta(), 1e-6);

        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // print("c0", c0)
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.045, 0.00, 0.00,
                        0.00, 0.045, 0.00,
                        0.00, 0.00, 0.005)),
                c0,
                0.001);
        Vector s0 = est.sigma_pose2(Key.X(0));
        // print(s0)
        // i don't really understand why the sigma is smaller than the prior sigma
        TestUtil.assertAllClose(
                new Vector(new double[] {
                        0.212, 0.212, 0.071 }),
                s0,
                0.001);

        // this is the x value from above
        Pose2 p1 = est.mean_pose2(Key.X(1));
        assertEquals(0.1, p1.x(), 1e-6);
        assertEquals(0, p1.y(), 1e-6);
        assertEquals(0, p1.theta(), 1e-6);

        m = est.marginal_covariance();
        Matrix c1 = m.marginalCovariance(Key.X(1));
        // print("c1", c1)
        //
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.045, 0.00, 0.00,
                        0.00, 0.045, 0.00,
                        0.00, 0.00, 0.005)),
                c1,
                0.001);
        Vector s1 = est.sigma_pose2(Key.X(1));
        // print(s1)
        // odometry is pretty accurate so the sigma is about the same
        TestUtil.assertAllClose(new Vector(new double[] {
                0.212, 0.212, 0.071 }),
                s1,
                0.001);
    }

    /**
     * combined rotation and translation, no wheel slip, should yield exact
     * solution.
     */
    @Test
    void test_odometry_1() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        // initial position at origin, 1m wheelbase
        Estimate est = new Estimate(100000);
        est.init();

        SharedNoiseModel odometry_noise = SharedNoiseModel.Sigmas(
                new Vector3(0.01, 0.01, 0.01));

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        Odometry.SwerveModulePositions positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)));

        est.odometry(0, positions, odometry_noise);

        est.add_state(1, new Pose2());

        // This is a rotating translation that should end up rotated 90 to the left
        // and 1m behind

        positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        Math.sqrt(2) * Math.PI / 2,
                        Odometry.RotR2.fromDegrees(135)),
                new Odometry.SwerveModulePosition100(
                        Math.PI / 2, Odometry.RotR2.fromDegrees(90)),
                new Odometry.SwerveModulePosition100(
                        Math.PI / 2, Odometry.RotR2.fromDegrees(180)),
                new Odometry.SwerveModulePosition100(
                        0.0, Odometry.RotR2.fromDegrees(0)));
        odometry_noise = SharedNoiseModel.Sigmas(
                new Vector3(0.01, 0.01, 0.01));
        est.odometry(1, positions, odometry_noise);

        est.update();

        assertEquals(2, est.result_size());

        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-6);
        assertEquals(0, p0.y(), 1e-6);
        assertEquals(0, p0.theta(), 1e-6);

        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // print("c0", c0)
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.045, 0.00, 0.00,
                        0.00, 0.045, 0.00,
                        0.00, 0.00, 0.005)),
                c0,
                0.001);

        Vector s0 = est.sigma_pose2(Key.X(0));
        // print(s0)
        // i don't really understand why the sigma is smaller than the prior sigma
        TestUtil.assertAllClose(
                new Vector(new double[] {
                        0.212, 0.212, 0.071 }),
                s0,
                0.001);

        // this is the x value from above
        Pose2 p1 = est.mean_pose2(Key.X(1));
        assertEquals(-1, p1.x(), 1e-6);
        assertEquals(0, p1.y(), 1e-6);
        assertEquals(Math.PI / 2, p1.theta(), 1e-6);

        m = est.marginal_covariance();
        Matrix c1 = m.marginalCovariance(Key.X(1));
        // print("c1", c1)
        // curve means correlating x and theta?
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.05, 0.00, -0.005,
                        0.00, 0.045, 0.00,
                        -0.005, 0.00, 0.005)),
                c1,
                0.001);

        Vector s1 = est.sigma_pose2(Key.X(1));
        // print(s1)
        // a bit more x err than the straight course
        TestUtil.assertAllClose(
                new Vector(new double[] { 0.224, 0.212, 0.071 }),
                s1,
                0.001);
    }

    /** add some wheel slip to the above case. */
    @Test
    void test_odometry_2() throws Throwable {
        SharedNoiseModel PRIOR_NOISE = SharedNoiseModel.Sigmas(
                new Vector3(0.3, 0.3, 0.1));

        // initial position at origin, 1m wheelbase
        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, PRIOR_NOISE);

        Odometry.SwerveModulePositions positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)),
                new Odometry.SwerveModulePosition100(
                        0, new Odometry.RotR2(1, 0)));

        SharedNoiseModel odometry_noise = SharedNoiseModel.Sigmas(
                new Vector3(0.01, 0.01, 0.01));
        // this should just record the positions and timestamp
        est.odometry(0, positions, odometry_noise);

        est.add_state(1, new Pose2());
        // This is a rotating translation that should end up rotated 90 to the left
        // and 1m behind
        positions = new Odometry.SwerveModulePositions(
                new Odometry.SwerveModulePosition100(
                        Math.sqrt(2) * Math.PI / 2 + 0.1, // inconsistency here
                        Odometry.RotR2.fromDegrees(135)),
                new Odometry.SwerveModulePosition100(
                        Math.PI / 2, Odometry.RotR2.fromDegrees(90)),
                new Odometry.SwerveModulePosition100(
                        Math.PI / 2, Odometry.RotR2.fromDegrees(180)),
                new Odometry.SwerveModulePosition100(0.0,
                        Odometry.RotR2.fromDegrees(0)));
        est.odometry(1, positions, odometry_noise);

        est.update();

        assertEquals(2, est.result_size());
        Pose2 p0 = est.mean_pose2(Key.X(0));
        assertEquals(0, p0.x(), 1e-6);
        assertEquals(0, p0.y(), 1e-6);
        assertEquals(0, p0.theta(), 1e-6);

        Marginals m = est.marginal_covariance();
        Matrix c0 = m.marginalCovariance(Key.X(0));
        // print("c0", c0)
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.045, 0.00, 0.00,
                        0.00, 0.045, 0.00,
                        0.00, 0.00, 0.005)),
                c0,
                0.001);

        Vector s0 = est.sigma_pose2(Key.X(0));
        // print(s0)
        // i don't really understand why the sigma is smaller than the prior sigma
        TestUtil.assertAllClose(
                new Vector(new double[] {
                        0.212, 0.212, 0.071 }),
                s0,
                0.001);

        Pose2 p1 = est.mean_pose2(Key.X(1));
        // a little extra rolling of one wheel means we went a little further in x
        assertEquals(-1.018, p1.x(), 1e-3);
        // and scooted a little to the right
        assertEquals(-0.018, p1.y(), 1e-3);
        // and over-rotated a little
        assertEquals(1.606, p1.theta(), 1e-3);

        m = est.marginal_covariance();
        Matrix c1 = m.marginalCovariance(Key.X(1));
        // print("c1", c1)
        //
        TestUtil.assertAllClose(
                new Matrix(new Matrix3(//
                        0.050, 0.000, -0.005,
                        0.000, 0.045, 0.000,
                        -0.005, 0.000, 0.005)),
                c1,
                0.001);

        Vector s1 = est.sigma_pose2(Key.X(1));
        // print(s1)
        // very slightly more error in x
        TestUtil.assertAllClose(
                new Vector(new double[] {
                        0.224, 0.212, 0.071 }),
                s1,
                0.001);
    }
}
