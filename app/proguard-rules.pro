# R8 rules for the release build.
# Android components (the keyboard service, the activity) are kept automatically from the manifest,
# and the app uses no reflection, so no extra keep rules are needed. If the emulator test fails on the
# release build, add the missing rule here, with a comment saying why.

# The emulator test library (androidx.test) mentions error-prone annotations that exist only at compile
# time. R8 reports them as missing when it shrinks the test APK. They are never used at run time.
-dontwarn com.google.errorprone.annotations.**
