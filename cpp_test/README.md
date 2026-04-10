# C++ Test

A sample bit of C++ code to wrap, so that FFM can see it.

See studies/ffm_test.

There are a lot of GTSAM examples here.  GTSAM uses return value
optimization ("RVO") extensively: a stack-allocated return value is
"adopted" by the calling frame.  RVO doesn't work with
Java FFM, which allocates a MemorySegment and copies the value.

For tiny return values, this extra copy doesn't matter.

# Building

Cmake produces libraries like:

out/build/GCC..blahblah../gtsam_wrap/libgtsam_wrap.so
out/build/GCC..blahblah../src/libcpp_test.so

to use these with java, i just copied them to the java
project.  There's one copy at the root level, which is
used when you click the "run" button on a "main" method,
and there's another copy at the "app" level, which is
used when you run the tests in vscode.