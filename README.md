# Java GTSAM

An experiment to use GTSAM with the Java Foreign Function and Memory API (FFM).

It includes just enough of GTSAM for my FRC smoothing use case.

## Example

Here's a complete example, a chain of many `between` factors
implemented using `CustomFactor` (see `CustomFactorTest.testMultiOptimization()`):

```java
        SharedNoiseModel noise_model = SharedNoiseModel.Unit(3);
        Pose2 expected = new Pose2(1, 0, 0);
        NonlinearFactorGraph factorGraph = new NonlinearFactorGraph();
        factorGraph.add(PriorFactor.PriorFactorPose2(
                new Key(0),
                new Pose2(),
                SharedNoiseModel.Sigmas(new Vector3(0.001, 0.001, 0.001))));
        int N = 10000;
        Values initialValues = new Values();
        for (int i = 0; i < N; ++i) {
            initialValues.insert(new Key(i), new Pose2(0, 0, 0));
            if (i > 0) {
                CustomErrorFunction error_func = new CustomErrorFunction() {
                    @Override
                    public Vector apply(CustomFactor factor,
                                        Values v,
                                        JacobianVector H) throws Throwable {
                        Pose2 gT1 = v.atPose2(factor.keys().at(0));
                        Pose2 gT2 = v.atPose2(factor.keys().at(1));
                        Pose2 between = gT1.between(gT2);
                        Vector error = new Vector(
                            expected.localCoordinates(between));
                        if (H != null) {
                            H.insert(
                                0,
                                between.inverse().AdjointMap().unaryMinus());
                            H.insert(
                                1,
                                Matrix3.identity());
                        }
                        return error;
                    }
                };
                factorGraph.add(CustomFactor.newCustomFactor(
                        noise_model,
                        new KeyVector(new Key(i - 1), new Key(i)),
                        error_func));
            }
        }
        LevenbergMarquardtParams params = new LevenbergMarquardtParams();
        LevenbergMarquardtOptimizer optimizer =
            new LevenbergMarquardtOptimizer(
                factorGraph, initialValues, params);
        Values result = optimizer.optimize();
```


## Interface design

The general idea is to use Java proxy objects backed by
pointers referring to (mostly) C-heap-allocated objects.

GTSAM functions usually return values, and C++
[return value optimization](https://en.wikipedia.org/wiki/Copy_elision#Return_value_optimization) ("RVO") avoids any
sort of extra copying.  But we pass those values to copy
constructors of heap-allocated results (so we can pass
the pointer alone).  Does RVO apply in this case (initializing
the heap allocation instead of using a stack-allocated
temporary)?  Maybe?

Each Java object is created using an FFM downcall, which returns
a `ValueLayout.ADDRESS` containing the pointer.  This pointer
is "owned" by the Java objects, so the Java objects use a
Java `Cleaner` to downcall to a deleter on the C side upon
garbage-collection.  In some cases, the pointer is pointing
to a `shared_ptr`, so deleting it may only decrement the
reference count.

All the interface types are either pointers (`ValueLayout.ADDRESS`)
or primitives (e.g. `ValueLayout.JAVA_DOUBLE`), with one exception,
when a `Pair` is returned in one case: here we pass a pair
of pointers.

For the `CustomFactor` callback, there is an FFM upcall.  The
Java side again uses pointers to the references used in each
callback.  These are not owned, so they are not deleted by the
`Cleaner`.

There's no framework for the interface itself (analogous to
the gtsam wrap library).

## Java Interface

See the `ffm_test` directory.

I used the most vanilla vscode possible:

* created the Java project using vscode's vanilla "create java project" thing.
* added a version 25 JDK and told vscode about it, using the "project settings" thing,
which is part of the redhat extension.
* also had to tell gradle about the version (i.e. `JavaLanguageVersion.of(25)`)

A typical Java proxy object will have some static downcall handles
for creation, deletion, and access, e.g.:

```java
public class Rot2 extends ForeignObject {
    private static final MethodHandle Rot2 = Lib.down(
            "Rot2", ADDRESS, JAVA_DOUBLE);
    private static final MethodHandle Rot2_delete = Lib.downVoid(
            "Rot2_delete", ADDRESS);
    private static final MethodHandle Rot2_theta = Lib.down(
            "Rot2_theta", JAVA_DOUBLE, ADDRESS);
...
    public Rot2(MemorySegment p) {
        super(p, Rot2_delete);
    }
    public Rot2(double theta) throws Throwable {
        this((MemorySegment) Rot2.invokeExact(theta));
    }
    public double theta() throws Throwable {
        return (double) Rot2_theta.invokeExact(ptr);
    }
}
```

More interesting examples:

* `ForeignObject` the superclass that implements deletion.
* `shared_ptr` which points at a C heap-allocated
`std::shared_ptr` object.
* `CustomFactor` interesting that it is not *that* much slower
than the C++ native equivalent, maybe 75% as fast, at least for
the cases I looked at.
* `GaussianFactor` includes the use of `Pair`.

The interface library (see below) is loaded by name:

```java
public static final SymbolLookup lib =
    SymbolLookup.libraryLookup(
        "../../cpp_test/bin/libgtsam_wrap.so", arena);
```

In a real application this would be found from an
unpacked jar, I guess.


## C Interface

FFM looks up `extern "C"` (unmangled) symbols, so we provide
a file for each GTSAM header we're using, for example:

```C
#include <gtsam/geometry/Rot2.h>

extern "C" {
gtsam::Rot2* Rot2(double theta) {
    return new gtsam::Rot2(theta);
}
void Rot2_delete(gtsam::Rot2* p) {
    delete p;
}
double Rot2_theta(const gtsam::Rot2* p) {
    return p->theta();
}
}
```
Overloads are indicated using the parameter types (the same
way the normal mangler does it), e.g.:

```C
gtsam::Pose2* Pose2Rot2Point2(
    gtsam::Rot2* r,
    gtsam::Point2* t) {
    return new gtsam::Pose2(*r, *t);
}
```

The C side is built using CMake referencing the gtsam
library (see below) by absolute path.  This certainly isn't
the right way to do it, but OK for this experiment.  :-)

The Cmake part can be done like this:

```
cmake .
make
```

For cross compiling:

* copy `cross.cmake` to cpp_test
* edit gtsam_wrap/CMakeLists.txt to reference the cross build
* run:
```
cmake . -DCMAKE_TOOLCHAIN_FILE=./cross.cmake
make
```



## Building GTSAM

To build GTSAM, I followed these steps.

* downloaded the [4.3a1 release tar file](https://github.com/borglab/gtsam/archive/refs/tags/4.3a1.tar.gz) 
from github.
* unpacked it somewhere handy in my home directory
* built with a few flags:
```
cmake -S . -B build \
    -DGTSAM_ENABLE_BOOST_SERIALIZATION=OFF \
    -DGTSAM_USE_BOOST_FEATURES=OFF \
    -DGTSAM_THROW_CHEIRALITY_EXCEPTION=OFF \
    -DGTSAM_BUILD_UNSTABLE=OFF

cmake --build build --target check
```

This produced the library: `./build/gtsam/libgtsam.so` used
above.

For cross compiling, I copied the toolchain file above and added the flag
```
-DCMAKE_TOOLCHAIN_FILE=../cross.cmake
```


## Running on SystemCore

To keep things simple, I made a jar from ffm_test, using vscode.

I copied the jar and the libraries using scp:
```
scp ffm_test.jar systemcore@192.168.3.45:
scp libgtsam_wrap.so systemcore@192.168.3.45:
scp libgtsam.so.4 systemcore@192.168.3.45:
scp 3rdparty/metis/libmetis/libmetis-gtsam.so systemcore@192.168.3.45:
scp 3rdparty/cephes/libcephes-gtsam.so.1 systemcore@192.168.3.45:

```

I checked the dependencies by running ld on the wrapper
```
ld libgtsam_wrap.so 
```
With all the libraries present, it complains only of not finding an entry point,
which of course is fine.

Then run the jar
```
java -jar ./ffm_test.jar
```

And you should see the simulator/estimator example output scrolling by.


## TODO

* Finish marking the shared_ptr referent to prevent deletion
* Clean PinholeCamera and BetweenFactor
* Expand the simulation use cases
* Add simulation visualization