rm -rf sources/bombsim-runtime
jlink --add-modules java.base,java.desktop,java.logging,jdk.unsupported --strip-debug --no-header-files --no-man-pages --compress=zip-9 --output sources/bombsim-runtime
rm -rf sources/bombsim-runtime/legal
rm -rf sources/bombsim-runtime/lib/server/classes*.jsa
rm -rf sources/bombsim-runtime/bin
du -sh sources/bombsim-runtime