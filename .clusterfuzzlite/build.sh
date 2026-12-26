#!/bin/bash -eu
# Compiles the Android-free model and data code and the Jazzer targets, then writes one launcher per target
# (the standard OSS-Fuzz JVM layout).

data=app/src/main/java/app/tend/data
kotlinc app/src/main/java/app/tend/model "$data"/{Backup,Profile,Rows,Sanitize}.kt .clusterfuzzlite/fuzzers \
  -cp "$JAZZER_API_PATH:/opt/libs/json.jar:/opt/libs/room-common.jar" -jvm-target 17 -d "$OUT/tend-fuzz.jar"
cp /opt/kotlinc/lib/kotlin-stdlib.jar /opt/libs/*.jar "$OUT/"

RUNTIME_CLASSPATH='$this_dir/tend-fuzz.jar:$this_dir/kotlin-stdlib.jar:$this_dir/json.jar:$this_dir/room-common.jar:$this_dir'
for target in $(grep -l fuzzerTestOneInput .clusterfuzzlite/fuzzers/*.kt); do
  name=$(basename "$target" .kt)
  cat > "$OUT/$name" <<LAUNCHER
#!/bin/bash
# LLVMFuzzerTestOneInput for fuzzer detection.
this_dir=\$(dirname "\$0")
LD_LIBRARY_PATH="$JVM_LD_LIBRARY_PATH":\$this_dir \\
\$this_dir/jazzer_driver --agent_path=\$this_dir/jazzer_agent_deploy.jar \\
  --cp=$RUNTIME_CLASSPATH --target_class=$name --jvm_args="-Xmx2048m" \$@
LAUNCHER
  chmod +x "$OUT/$name"
done
