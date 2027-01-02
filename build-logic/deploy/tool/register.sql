-- Server and project cards; idempotent. psql -v user=<ssh user> -v home=<its home>
INSERT INTO servers (id, data) VALUES ('srv-trellis-vps', jsonb_build_object(
  'id', 'srv-trellis-vps', 'name', 'trellis-vps', 'host', '127.0.0.1', 'port', 22, 'username', :'user',
  'auth', jsonb_build_object('type', 'key', 'keyPath', '/app/data/server-keys/srv-trellis-vps.key'),
  'maxConcurrentBuilds', 1, 'note', 'Host của Trellis (SSH từ 127.0.0.1)'))
ON CONFLICT (id) DO UPDATE SET data = EXCLUDED.data;

DELETE FROM projects WHERE id LIKE 'prj-t%';
INSERT INTO projects (id, data)
SELECT id, jsonb_build_object(
  'id', id, 'name', name, 'serverId', 'srv-trellis-vps', 'buildServerId', null,
  'rootDir', :'home' || '/trellis-deploy', 'buildDir', null, 'branch', 'main', 'skipSync', true,
  'framework', 'docker-generic', 'buildMode', 'host', 'builderImage', null, 'steps', null,
  'artifactPath', null, 'backupKeep', 5, 'configFiles', '[]'::jsonb, 'allowedUsers', '{}'::jsonb,
  'deploy', jsonb_build_object('kind', 'script', 'script', 'scripts/' || script, 'scriptArgs', args))
FROM (VALUES
  ('prj-t01', 'Triển khai - 1 Backend',        'deploy-backend.sh', ''),
  ('prj-t02', 'Triển khai - 2 AI workers',     'deploy-ai.sh',      ''),
  ('prj-t03', 'Triển khai - 3 Web',            'deploy-web.sh',     ''),
  ('prj-t04', 'Rollback - Backend',            'rollback.sh',       'backend'),
  ('prj-t05', 'Rollback - AI workers',         'rollback.sh',       'ai'),
  ('prj-t06', 'Rollback - Web',                'rollback.sh',       'web'),
  ('prj-t07', 'Xem - Trạng thái container',    'status.sh',         ''),
  ('prj-t08', 'Xem - Kafka',                   'kafka.sh',          ''),
  ('prj-t09', 'Xem - Log backend',             'logs.sh',           'backend'),
  ('prj-t10', 'Xem - Log AI workers',          'logs.sh',           'ai'),
  ('prj-t11', 'Xem - Log web',                 'logs.sh',           'web')
) AS p(id, name, script, args);
