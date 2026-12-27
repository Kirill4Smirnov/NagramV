{ pkgs ? import <nixpkgs> {}, android ? false, fdroid ? false }:

let
  withAndroid = android || fdroid;
  sdk = (pkgs.androidenv.composeAndroidPackages {
    platformVersions = [ "36" "37.0" ];
    buildToolsVersions = [ "36.0.0" ];
    includeNDK = true;
    ndkVersions = [ "27.2.12479018" "28.2.13676358" ];
    includeCmake = true;
    cmakeVersions = [ "3.22.1" "3.31.6" ];
  }).androidsdk;
  sdkRoot = "${sdk}/libexec/android-sdk";
in pkgs.mkShell ({
  packages = [ pkgs.jdk21 pkgs.git pkgs.python3 ]
    ++ pkgs.lib.optionals withAndroid [ sdk pkgs.ninja pkgs.nasm pkgs.perl ]
    ++ pkgs.lib.optionals fdroid [ pkgs.fdroidserver pkgs.zbar ];
  JAVA_HOME = pkgs.jdk21.home;
} // pkgs.lib.optionalAttrs withAndroid {
  ANDROID_HOME = sdkRoot;
  GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdkRoot}/build-tools/36.0.0/aapt2";
})
