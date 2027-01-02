#!/bin/sh
# deploy-backend.sh [ref]   (the tool passes the box beside Deploy as DEPLOY_REF; default main)
. "$(dirname "$0")/lib.sh"
lock
SHA=$(resolve trellis-backend "${DEPLOY_REF:-${1:-main}}" 8)
IMAGE=trellis/backend:$SHA$SUFFIX
# Built beside the backend: its Dockerfile is part of the same commit.
BACKUP_IMAGE=trellis/backup:$SHA$SUFFIX
check_sizes
if have_image "$IMAGE" && have_image "$BACKUP_IMAGE"; then
  say "Image $SHA$SUFFIX đã có trên server, dùng lại"
else
  no_build "$SHA"
  workdir
  export_commit trellis-backend "$SHA"
  SRC=$WORK/trellis-backend
  use_builder
  say "Build image $BACKUP_IMAGE"
  cached_build backup --platform linux/amd64 --load -t "$BACKUP_IMAGE" "$SRC/build-logic/deploy/backup"
  if ! have_image "$IMAGE"; then
    mkdir -p "$BASE/cache/gradle/init.d"
    # Gradle drops what no build has used for a day (1 is its minimum).
    cp "$BASE/scripts/gradle-cache.init.gradle" "$BASE/cache/gradle/init.d/trellis-cache.gradle"
    # Same JDK build as the runtime image of this commit; Gradle comes from the repo's wrapper.
    JDK=$(sed -n 's/^ARG JRE_IMAGE=eclipse-temurin:\([^-]*\)-jre-noble.*/\1/p' "$SRC/build-logic/docker/backend.Dockerfile")
    [ -n "$JDK" ] || die "không đọc được phiên bản JDK từ backend.Dockerfile"
    say "Build jar $SHA bằng JDK $JDK (tối đa 8 CPU)"
    nice -n 10 docker run --rm --init --name "trellis-gradle-$$" --cpus 8 --cpu-shares 512 --memory 12g \
      --user "$(id -u):$(id -g)" -e HOME=/tmp -e GRADLE_USER_HOME=/gradle \
      -v "$BASE/cache/gradle:/gradle" -v "$SRC:/src" -w /src "eclipse-temurin:$JDK-jdk-noble" \
      ./gradlew --no-daemon --max-workers=8 --console=plain :trellis-app:bootJar
    say "Build image $IMAGE"
    cached_build backend --platform linux/amd64 --load -f "$SRC/build-logic/docker/backend.Dockerfile" \
      --build-arg VERSION="$SHA" --build-arg REVISION="$SHA" -t "$IMAGE" "$SRC"
  fi
  release_builder
fi
[ -z "${NO_DEPLOY:-}" ] || exit 0 # rollback.sh only wanted the image
[ -z "${BUILD_ONLY:-}" ] || { say "BUILD_ONLY: $IMAGE, không deploy"; exit 0; }
protected switch_backend "$SHA"
