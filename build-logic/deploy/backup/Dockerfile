# Backup job: pg_dump of the same PostgreSQL release as the server, restic (encryption, checksums,
# retention) and rclone (copy of the picture bucket).
FROM postgres:17.12-alpine3.24@sha256:34261f594522cf41dfcb76aefd42b9d201098b0e6b23c9c68733f169e4218b6f
RUN apk add --no-cache 'restic~=0.18' 'rclone~=1.75' \
 && mkdir -p /state /metrics \
 && chown postgres:postgres /state /metrics
COPY --chmod=0755 trellis-backup.sh /usr/local/bin/trellis-backup
ENV RESTIC_CACHE_DIR=/state/cache HOME=/state
USER postgres
ENTRYPOINT ["trellis-backup"]
CMD ["loop"]
