package org.team100.foreign;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

public class Lib {
    public static final Arena arena = Arena.ofAuto();
    // This is where the sibling project puts the library.
    // Note the two-level relative path, which is relevant when
    // running tests from vscode.

    // This is for running tests on my desktop.
    // public static final SymbolLookup lib = SymbolLookup.libraryLookup(
    // "../../cpp_test/bin/libgtsam_wrap.so", arena);

    // This is for running executables on my desktop.
    // public static final SymbolLookup lib = SymbolLookup.libraryLookup(
    // "../cpp_test/bin/libgtsam_wrap.so", arena);

    // This is for the Systemcore experiment, put everything in CWD.
    // for ld to find it, you need to say
    // export LD_LIBRARY_PATH=$LD_LIBRARY_PATH:.
    public static final SymbolLookup lib = SymbolLookup.libraryLookup(
            "libgtsam_wrap.so", arena);

    public static final Linker linker = Linker.nativeLinker();

    public static MethodHandle down(
            String name, ValueLayout returnType, ValueLayout... parameterTypes) {
        return linker.downcallHandle(
                lib.findOrThrow(name),
                FunctionDescriptor.of(returnType, parameterTypes));
    }

    public static MethodHandle downVoid(
            String name, ValueLayout... parameterTypes) {
        return linker.downcallHandle(
                lib.findOrThrow(name),
                FunctionDescriptor.ofVoid(parameterTypes));
    }
}
