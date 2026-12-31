cmake_minimum_required(VERSION 3.22.1)
project(rescanner_core CXX)

find_package(OpenCV REQUIRED CONFIG)

add_library(rescanner_core SHARED scan_core.cpp jni_bridge.cpp)
target_compile_options(rescanner_core PRIVATE -Wall -Wextra -O2)
target_link_libraries(rescanner_core PRIVATE OpenCV::opencv_java4 log)
