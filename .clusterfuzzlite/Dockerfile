# ClusterFuzzLite fuzzes Tend's Android-free input handling with Jazzer (coverage-guided).
FROM gcr.io/oss-fuzz-base/base-builder-jvm@sha256:81dacd79715e0ca963dbb57e387ee416635425ca7c8618f563cbed39a4a417ec
ARG KOTLIN=2.5.0
ARG KOTLIN_SHA256=eed3e0c994d7588d27f74e80c5623a97118006d78ed2c5bb756af97903815a27
RUN curl -fsSL -o /tmp/kotlinc.zip "https://github.com/JetBrains/kotlin/releases/download/v${KOTLIN}/kotlin-compiler-${KOTLIN}.zip" \
    && echo "${KOTLIN_SHA256}  /tmp/kotlinc.zip" | sha256sum -c - \
    && unzip -q /tmp/kotlinc.zip -d /opt && rm /tmp/kotlinc.zip
# For reading a saved copy: JSON, and Room's annotations on the rows. Same versions as gradle/libs.versions.toml, same
# checksums as gradle/verification-metadata.xml.
ARG JSON=20250517
ARG JSON_SHA256=3ea61b2a06e31edf1c91134fe9106b0ebb16628be169f3db75bc7a2b06b45796
ARG ROOM=2.8.5
ARG ROOM_SHA256=dc7b4e1a75a790f29c97afd5516b8bf8002d9b6e83e295bc569b33566f3b1ec0
RUN mkdir /opt/libs \
    && curl -fsSL -o /opt/libs/json.jar "https://repo1.maven.org/maven2/org/json/json/${JSON}/json-${JSON}.jar" \
    && curl -fsSL -o /opt/libs/room-common.jar "https://dl.google.com/dl/android/maven2/androidx/room/room-common-jvm/${ROOM}/room-common-jvm-${ROOM}.jar" \
    && printf '%s  %s\n' "$JSON_SHA256" /opt/libs/json.jar "$ROOM_SHA256" /opt/libs/room-common.jar | sha256sum -c -
ENV PATH="/opt/kotlinc/bin:${PATH}"
COPY . $SRC/tend
WORKDIR $SRC/tend
COPY .clusterfuzzlite/build.sh $SRC/
