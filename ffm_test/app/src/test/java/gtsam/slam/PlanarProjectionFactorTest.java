package gtsam.slam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import field.FieldMap;
import gtsam.Cal3DS2;
import gtsam.Key;
import gtsam.LevenbergMarquardtOptimizer;
import gtsam.Marginals;
import gtsam.Matrix;
import gtsam.Matrix3;
import gtsam.NonlinearFactorGraph;
import gtsam.PlanarProjectionFactor1;
import gtsam.Point2;
import gtsam.Point3;
import gtsam.Pose2;
import gtsam.Pose3;
import gtsam.PriorFactor;
import gtsam.Rot3;
import gtsam.SharedNoiseModel;
import gtsam.Values;
import gtsam.Vector;
import gtsam.Vector2;
import gtsam.Vector3;
import gtsam.shared_ptr;
import pose_estimator.simulation.CircleSimulator;
import util.TestUtil;

/** See gtsam/slam/tests/testPlanarProjectionFactor.cpp */
public class PlanarProjectionFactorTest {
    /** Example: center projection and Jacobian */
    @Test
    void testError1() throws Throwable {
        Point3 landmark = new Point3(1, 0, 0);
        Point2 measured = new Point2(200, 200);
        Rot3 r = new Rot3(//
                0, 0, 1, //
                -1, 0, 0, //
                0, -1, 0);
        Point3 t = new Point3(0, 0, 0);
        Pose3 offset = new Pose3(r, t);
        Cal3DS2 calib = new Cal3DS2(200, 200, 0, 200, 200, 0, 0, 0, 0, 1e-5);
        Vector2 sigmas = new Vector2(1, 1);
        SharedNoiseModel model = SharedNoiseModel.Sigmas(sigmas);
        Key x0 = Key.X(0);
        shared_ptr<PlanarProjectionFactor1> factor = PlanarProjectionFactor1.newPlanarProjectionFactor1(
                x0, landmark, measured, offset, calib, model);
        Pose2 pose = new Pose2(0, 0, 0);
        Matrix H = new Matrix();
        Vector2 error = factor.get().evaluateError(pose, H);
        assertEquals(0, error.at(0));
        assertEquals(0, error.at(1));

        assertEquals(0, H.at(0, 0));
        assertEquals(200, H.at(0, 1));
        assertEquals(200, H.at(0, 2));
        assertEquals(0, H.at(1, 0));
        assertEquals(0, H.at(1, 1));
        assertEquals(0, H.at(1, 2));
        // verify deletion
        landmark = null;
        error = null;
        t = null;
        measured = null;
        System.gc();
        Thread.sleep(500);
    }

    /** Example: upper left corner projection and Jacobian */
    @Test
    void testError2() throws Throwable {
        Point3 landmark = new Point3(1, 1, 1);
        Point2 measured = new Point2(0, 0);
        Pose3 offset = new Pose3(
                new Rot3(0, 0, 1, //
                        -1, 0, 0, //
                        0, -1, 0),
                new Point3(0, 0, 0));
        Cal3DS2 calib = new Cal3DS2(200, 200, 0, 200, 200, 0, 0);
        SharedNoiseModel model = SharedNoiseModel.Sigmas(new Vector2(1, 1));
        shared_ptr<PlanarProjectionFactor1> factor = PlanarProjectionFactor1.newPlanarProjectionFactor1(Key.X(0),
                landmark, measured, offset, calib,
                model);
        Pose2 pose = new Pose2(0, 0, 0);
        Matrix H = new Matrix();
        Vector2 error = factor.get().evaluateError(pose, H);
        assertEquals(0, error.at(0));
        assertEquals(0, error.at(1));
        assertEquals(-200, H.at(0, 0));
        assertEquals(200, H.at(0, 1));
        assertEquals(400, H.at(0, 2));
        assertEquals(-200, H.at(1, 0));
        assertEquals(0, H.at(1, 1));
        assertEquals(200, H.at(1, 2));
    }

    /** Example: upper left corner projection and Jacobian with distortion */
    @Test
    void testError3() throws Throwable {
        Point3 landmark = new Point3(1, 1, 1);
        Point2 measured = new Point2(0, 0);
        Pose3 offset = new Pose3(
                new Rot3(0, 0, 1, //
                        -1, 0, 0, //
                        0, -1, 0),
                new Point3(0, 0, 0));
        Cal3DS2 calib = new Cal3DS2(200, 200, 0, 200, 200, -0.2, 0.1); // note distortion
        SharedNoiseModel model = SharedNoiseModel.Sigmas(new Vector2(1, 1));
        shared_ptr<PlanarProjectionFactor1> factor = PlanarProjectionFactor1.newPlanarProjectionFactor1(
                Key.X(0), landmark, measured, offset, calib, model);
        Pose2 pose = new Pose2(0, 0, 0);
        Matrix H = new Matrix();
        Vector2 error = factor.get().evaluateError(pose, H);
        assertEquals(0, error.at(0));
        assertEquals(0, error.at(1));
        assertEquals(-360, H.at(0, 0));
        assertEquals(280, H.at(0, 1));
        assertEquals(640, H.at(0, 2));
        assertEquals(-360, H.at(1, 0));
        assertEquals(80, H.at(1, 1));
        assertEquals(440, H.at(1, 2));
    }

    /** Example localization. */
    @Test
    void testSolve() throws Throwable {

        SharedNoiseModel pxModel = SharedNoiseModel.Sigmas(new Vector2(1, 1));
        // pose model is wide, so the solver finds the right answer.
        SharedNoiseModel xNoise = SharedNoiseModel.Sigmas(new Vector3(10, 10, 10));

        // landmarks
        Point3 l0 = new Point3(1, 0.1, 1);
        Point3 l1 = new Point3(1, -0.1, 1);

        // camera pixels
        Point2 p0 = new Point2(180, 0);
        Point2 p1 = new Point2(220, 0);

        // body
        Pose2 x0 = new Pose2(0, 0, 0);

        // camera z looking at +x with (xy) antiparallel to (yz)
        Pose3 c0 = new Pose3(
                new Rot3(0, 0, 1, //
                        -1, 0, 0, //
                        0, -1, 0), //
                new Point3(0, 0, 0));
        Cal3DS2 calib = new Cal3DS2(200, 200, 0, 200, 200, 0, 0);

        NonlinearFactorGraph graph = new NonlinearFactorGraph();
        graph.add(PlanarProjectionFactor1.newPlanarProjectionFactor1(
                Key.X(0), l0, p0, c0, calib, pxModel));
        graph.add(PlanarProjectionFactor1.newPlanarProjectionFactor1(
                Key.X(0), l1, p1, c0, calib, pxModel));
        graph.add(PriorFactor.PriorFactorPose2(Key.X(0), x0, xNoise));

        Values initialEstimate = new Values();
        initialEstimate.insert(Key.X(0), x0);

        // run the optimizer
        LevenbergMarquardtOptimizer optimizer = new LevenbergMarquardtOptimizer(
                graph, initialEstimate);

        Values result = optimizer.optimize();

        // verify that the optimizer found the right pose.
        TestUtil.assertPose2Equals(x0, result.atPose2(Key.X(0)), 2e-3);

        // covariance
        Marginals marginals = new Marginals(graph, result);
        Matrix cov = marginals.marginalCovariance(Key.X(0));

        TestUtil.assertAllClose(new Matrix(new Matrix3(//
                0.000012, 0.000000, 0.000000, //
                0.000000, 0.001287, -.001262, //
                0.000000, -.001262, 0.001250)), //
                cov, 3e-6);

        // pose stddev
        Vector sigma = cov.diagonal_cwiseSqrt();
        TestUtil.assertAllClose(new Vector(new double[] {
                0.0035, 0.0359, 0.0354 }), sigma, 1e-4);

    }

    /** Example from the simulator. */
    @Test
    void testSim() throws Throwable {
        CircleSimulator sim = new CircleSimulator(new FieldMap());
        long t0_us = 20000;
        sim.step(0.02);
        assertFalse(sim.gt_pixels.isEmpty());

        Pose2 state = new Pose2();

        for (int i = 0; i < sim.landmarks.size(); ++i) {
            Point3 landmark = sim.landmarks.get(i);
            Point2 px = sim.gt_pixels.get(i);
            SharedNoiseModel noise = SharedNoiseModel.Sigmas(
                    new Vector2(1, 1));
            shared_ptr<PlanarProjectionFactor1> f = PlanarProjectionFactor1.newPlanarProjectionFactor1(
                    Key.X(t0_us),
                    landmark,
                    px,
                    sim.camera_offset,
                    sim.calib,
                    noise);
            Matrix H = new Matrix();
            // error in pixels
            Vector2 e = f.get().evaluateError(state, H);
            e.print();
        }
    }
}