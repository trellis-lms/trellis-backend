#!/bin/sh
# One-shot, after the migrations: the service accounts the workers act as (X-Internal-Key +
# X-User-Id), one per role, and their ids for the worker containers. Safe to run again. The accounts
# have no password and no provider identity, so nobody can sign in as them.
set -eu

account() {
  # $1 file name in /ids, $2 role, $3 email, $4 display name
  psql -X -q -At -v ON_ERROR_STOP=1 -v email="$3" -v name="$4" -v role="$2" >"/ids/$1" <<'SQL'
INSERT INTO users (type, email, display_name, status, email_verified_at, created_at, updated_at)
VALUES ('SERVICE', :'email', :'name', 'ACTIVE', now(), now(), now())
ON CONFLICT (email) DO NOTHING;
INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by)
SELECT u.id, r.id, '*', '*', now(), 'deploy:worker-accounts'
  FROM users u JOIN role r ON r.tenant_id IS NULL AND r.name = :'role'
 WHERE u.email = :'email' AND u.type = 'SERVICE'
ON CONFLICT DO NOTHING;
SELECT u.id FROM users u JOIN role_grant g ON g.user_id = u.id JOIN role r ON r.id = g.role_id
 WHERE u.email = :'email' AND u.type = 'SERVICE' AND r.name = :'role';
SQL
  [ -s "/ids/$1" ] || { echo "no service account for role $2" >&2; exit 1; }
}

account transcript transcript-worker video-transcript-worker@service.invalid "Video transcript worker"
account word-topics word-topic-worker word-topic-worker@service.invalid "Word topic worker"
account public-sort video-sort-worker video-sort-worker@service.invalid "Video sort worker"
echo "worker accounts ready"
