find_package(Eigen3 REQUIRED)

add_library(gtsam_wrap SHARED
    BatchFixedLagSmoother.cpp
    BetweenFactorPose2.cpp
    Cal3DS2.cpp
    CustomFactor.cpp
    GaussianFactor.cpp
    JacobianVector.cpp
    KeyVector.cpp
    LevenbergMarquardtOptimizer.cpp
    LevenbergMarquardtParams.cpp
    Matrix.cpp
    Matrix3.cpp
    Marginals.cpp
    NoiseModel.cpp
    NonlinearFactor.cpp
    NonlinearFactorGraph.cpp
    PinholeCamera.cpp
    PlanarProjectionFactor.cpp
    Point2.cpp
    Point3.cpp
    Pose2.cpp
    Pose3.cpp
    PoseRotationPrior.cpp
    PriorFactor.cpp
    Rot2.cpp
    Rot3.cpp
    Symbol.cpp
    TangentVector.cpp
    Values.cpp
    Vector.cpp
    shared_ptr.cpp)

# For my desktop
   target_include_directories(gtsam_wrap PUBLIC
   /home/joel/GTSAM/BORGLAB/Release4.3a1/gtsam-4.3a1
   /home/joel/GTSAM/BORGLAB/Release4.3a1/gtsam-4.3a1/build)

# For systemcore
    # target_include_directories(gtsam_wrap PUBLIC
    # /home/joel/GTSAM/BORGLAB/CROSS/gtsam-4.3a1
    # /home/joel/GTSAM/BORGLAB/CROSS/gtsam-4.3a1/build)


# For my desktop
target_link_libraries(gtsam_wrap 
   /home/joel/GTSAM/BORGLAB/Release4.3a1/gtsam-4.3a1/build/gtsam/libgtsam.so
   Eigen3::Eigen)

# For systemcore
# target_link_libraries(gtsam_wrap 
#     /home/joel/GTSAM/BORGLAB/CROSS/gtsam-4.3a1/build/gtsam/libgtsam.so
#     Eigen3::Eigen)
