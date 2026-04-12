package app;

import field.FieldMap;
import gtsam.Key;
import gtsam.Pose2;
import gtsam.SharedNoiseModel;
import gtsam.Vector3;
import pose_estimator.Estimate;
import pose_estimator.simulation.CircleSimulator;
import util.Stats;

/**
 * The contents of a test, so i can run it from the command line more easily.
 * 
 * On my desktop, the "update" part is about 2 ms, using a window that includes
 * 6 variables.
 * 
 * On the SystemCore, the same measurement is about 2.8 ms.
 * 
 * In both desktop and SystemCore, this pegs one of the cpu cores, leaving the
 * others idle.
 */
public class App {
    public static void main(String[] args) throws Throwable {
        CircleSimulator sim = new CircleSimulator(new FieldMap());
        Estimate est = new Estimate(100000);
        est.init();

        Pose2 prior_mean = new Pose2(0, 0, 0);
        est.add_state(0, prior_mean);
        est.prior(0, prior_mean, SharedNoiseModel.Sigmas(
                new Vector3(100, 100, 100)));

        SharedNoiseModel odometry_noise = SharedNoiseModel.Sigmas(
                new Vector3(0.01, 0.01, 0.01));
        // this should just record the positions and timestamp
        est.odometry(0, sim.positions, odometry_noise);

        Pose2 state = new Pose2();

        Stats etStats = new Stats();
        Stats sizeStats = new Stats();
        Stats loopStats = new Stats();

        // System.out.println();
        // System.out.println(
        // " t, GT X, GT Y, GT ROT, EST X, EST Y, EST ROT, ERR X, ERR Y, ERR ROT");

        // gt_theta_0 = sim.gt_theta
        long loop0 = System.nanoTime();
        int statN = 0;
        long statT0 = System.nanoTime();
        for (int i = 1; i <= 100000; ++i) {
            // This takes a lot of time, 8ms (!)
            // System.gc();
            long t0_ns = System.nanoTime();

            // t0_us = 20000 * (i - 1)
            long t1_us = 20000 * i;
            // updates gt to t1
            sim.step(0.02);
            est.add_state(t1_us, state);
            est.odometry(t1_us, sim.positions, odometry_noise);
            // dtheta = sim.gt_theta - gt_theta_0
            est.gyro(t1_us, sim.gt_theta);
            // gt_theta_0 = sim.gt_theta

            if (sim.gt_pixels.size() > 0) {
                est.apriltag_for_smoothing_batch(
                        sim.landmarks, sim.gt_pixels, t1_us, sim.camera_offset, sim.calib);
            }
            est.update();
            long t1_ns = System.nanoTime();
            long et_ns = t1_ns - t0_ns;
            etStats.update(et_ns);
            sizeStats.update(est.result_size());

            double t = i * 0.02;
            double gt_x = sim.gt_x;
            double gt_y = sim.gt_y;
            double gt_theta = sim.gt_theta;

            // using just odometry without noise, the error
            // is exactly zero, all the time. :-)
            Pose2 p = est.mean_pose2(Key.X(t1_us));
            // use the previous estimate as the new estimate.
            state = p;
            double est_x = p.x();
            double est_y = p.y();
            double est_theta = p.theta();

            double err_x = est_x - gt_x;
            double err_y = est_y - gt_y;
            double err_theta = est_theta - gt_theta;

            // System.out.printf(
            // "%7.4f, %7.4f, %7.4f, %7.4f, %7.4f, %7.4f, %7.4f, %7.4f, %7.4f, %7.4f\n",
            // t, gt_x, gt_y, gt_theta, est_x, est_y, est_theta, err_x, err_y, err_theta);

            long loop1 = System.nanoTime();
            loopStats.update(loop1 - loop0);
            loop0 = loop1;

            statN++;
            if (i % 500 == 0) {
                long statT1 = System.nanoTime();
                double statETS = (statT1 - statT0) / 1e9;
                statT0 = statT1;
                double fps = statN / statETS;
                System.out.printf("Rate N %d ET (sec) %f FPS %f\n",
                        statN, statETS, fps);

                System.out.print("Loop ");
                loopStats.nanoDump();
                System.out.print("Update ");
                etStats.nanoDump();
                System.out.print("Result size ");
                sizeStats.dump();

                statN = 0;
                loopStats.reset();
                etStats.reset();
                sizeStats.reset();
                System.gc();
            }
        }

    }
}
