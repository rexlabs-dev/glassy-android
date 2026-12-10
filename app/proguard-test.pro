# Used ONLY for the CI emulator test of the release build (-PglassyTestBuild=release).
# The test runner lives in the same process as the app and needs libraries that R8 would remove from
# the app because the app itself never uses them. Libraries are kept whole here; the GLASSY code
# itself is still shrunk and renamed by R8, which is the part this test is meant to check.
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class androidx.tracing.** { *; }
-keep class androidx.annotation.** { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn androidx.tracing.**
# The device tests call GLASSY classes directly (for example the key layouts), so in this test run the
# app's own code keeps its names. This means the test does NOT prove R8 is safe for GLASSY code itself;
# it does prove that the shrunk resources, the manifest, the keyboard service and the trimmed
# libraries work. GLASSY uses no reflection, so renaming its code is low risk, but this is not tested.
-keep class com.glassy.keyboard.** { *; }
