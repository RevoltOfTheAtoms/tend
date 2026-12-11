# ClusterFuzzLite fuzzes Tend's pure-Kotlin input handling with Jazzer (coverage-guided).
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:81dacd79715e0ca963dbb57e387ee416635425ca7c8618f563cbed39a4a417ec
ARG KOTLIN=2.5.0
ARG KOTLIN_SHA256=eed3e0c994d7588d27f74e80c5623a97118006d78ed2c5bb756af97903815a27
RUN curl -fsSL -o /tmp/kotlinc.zip "https://github.com/JetBrains/kotlin/releases/download/v${KOTLIN}/kotlin-compiler-${KOTLIN}.zip" \
    && echo "${KOTLIN_SHA256}  /tmp/kotlinc.zip" | sha256sum -c - \
    && unzip -q /tmp/kotlinc.zip -d /opt && rm /tmp/kotlinc.zip
ENV PATH="/opt/kotlinc/bin:${PATH}"
COPY . $SRC/tend
WORKDIR $SRC/tend
COPY .clusterfuzzlite/build.sh $SRC/
