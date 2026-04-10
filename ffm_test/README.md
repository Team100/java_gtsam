# FFM Test

Joel's experiment with the Java Foreign Function and Memory API.

I created this using the vscode "create java project" thing, not the WPI thing.

I added a version 25 JDK and told vscode about it, using the "project settings" thing,
which is part of the redhat extension.

I also had to tell gradle about the version.

See studies/cpp_test.

## Trying it with GTSAM

I downloaded the 4.3a1 release tar file, and unpacked it.

I edited the root-level CMakeLists.txt file to turn off BOOST.

cmake -S . -B build

cmake --build build --target check

This produced build/gtsam/libgtsam.so

This seems to work fine.

## Interface patterns

The FFM doesn't understand C++ names, so everything has to be
wrapped in extern "C".  This will turn out to be a pretty big
file, but I guess that's ok?

There's a choice about whether the Java side will use the 
C++ struct layout.  For example, Rot2  has "c_" and
"s_" members, and these can be accessed from Java.  Using
this mechanism, objects can be created in Java and used
in C++, and objects created in C++ can be read by Java.

Direct access would shorten the extern file, but it seems like
a contract violation: these are *private* members, not an API.
The python wrapper does not work this way.

There could be some sort of auto-generator for the extern file,
like the way pybind works, but I'd kinda like to avoid that;
there's not that much here, really, and adding another
mysterious transform seems like the wrong way to go.  
We should use low-fixed-cost, high-variable-cost solutions
for things that we don't touch very often.

We can devise our own name-mangling scheme.  The only allowed characters
are letters, numbers, and the underscore.  

For example, for Rot2, we would want these identifiers:

```
Rot2       // constructor
Rot2_c     // accessor
Rot2_s     // accessor
Rot2_theta // accessor
```

For overloads, we need to indicate the types, like C++ does.

# Libraries

the cpp build makes files like libcpp_test.so and libgtsam_wrap.so.
I copied them to the root directory, and also to the app directory
so that the app could find them.