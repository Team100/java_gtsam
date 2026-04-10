cmake_minimum_required(VERSION 3.10.0)
set(CMAKE_LIBRARY_OUTPUT_DIRECTORY ${CMAKE_CURRENT_SOURCE_DIR}/bin)

project(cpp_test VERSION 0.1.0 LANGUAGES C CXX)

add_subdirectory(gtsam_wrap)