\set ON_ERROR_STOP on
-- One row, for one account, in every table that holds data about any signed-up person.
INSERT INTO video_learner (user_id, time_zone, created_at, updated_at, version)
VALUES (:person, 'Asia/Ho_Chi_Minh', now(), now(), 1) ON CONFLICT (user_id) DO NOTHING;
SELECT id AS learner FROM video_learner WHERE user_id = :person \gset

INSERT INTO user_identity (user_id, kind, issuer, external_id, email, created_at)
VALUES (:person, 'USER', 'https://accounts.google.com', :'google', :'email', now());
INSERT INTO user_credential (user_id, password_hash, password_changed_at)
VALUES (:person, 'not-a-real-hash', now());
INSERT INTO user_session (user_id, access_token_hash, refresh_token_hash, access_expires_at,
                          refresh_expires_at, created_at)
VALUES (:person, md5('a' || :person), md5('r' || :person), now() + interval '1 hour',
        now() + interval '1 day', now())
RETURNING id AS session \gset
INSERT INTO user_session_history (session_id, user_id, created_at, client_ip, user_agent)
VALUES (:session, :person, now(), :'ip', :'agent');
INSERT INTO user_action_token (user_id, token_type, token_hash, expires_at, created_at)
VALUES (:person, 'RESET_PASSWORD', md5('t' || :person), now() + interval '15 minutes', now());
INSERT INTO identity_mail_job (action_hash, key_version, payload, next_attempt_at, created_at)
VALUES (md5('t' || :person), 'v1', 'sealed', now() + interval '1 day', now());
INSERT INTO oauth_link_request (user_id, issuer, external_id, email, token_hash, attempts,
                                expires_at, created_at)
VALUES (:person, 'https://accounts.google.com', :'google' || '-link', :'email', md5('o' || :person),
        0, now() + interval '10 minutes', now());
INSERT INTO preview_session (user_id, audience, resource_type, resource_id, content_version,
                             started_at, expires_at)
VALUES (:person, 'LEARNER', 'course', '1', 'PUBLISHED', now(), now() + interval '1 hour');
INSERT INTO user_guide_preference (user_id, role, guide_key, enabled, updated_at)
VALUES (:person, 'STUDENT', 'welcome', FALSE, now());
INSERT INTO user_feedback (user_id, kind, message, page_path, ui_language, state, version,
                           created_at, updated_at)
VALUES (:person, 'IDEA', 'from ' || :'name', '/learn', 'en', 'NEW', 1, now(), now());
INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by)
SELECT :person, id, '*', '*', now(), 'fixture' FROM role
 WHERE tenant_id IS NULL AND name = 'learner';
INSERT INTO role_grant_removal (user_id, role_id, removed_at, removed_by)
SELECT :person, id, now(), 'fixture' FROM role
 WHERE tenant_id IS NULL AND name = 'instructor';

INSERT INTO outbox_event (event_id, event_type, aggregate_type, aggregate_id, partition_key, shard,
                          topic, payload, status, published_at)
VALUES (gen_random_uuid(), 'assessment.practice-run.recorded', 'PracticeRun', '1', '1', 0, 'x',
        jsonb_build_object('learnerId', CAST(:person AS text), 'note', CAST(:'name' AS text)),
        'PUBLISHED', now());
INSERT INTO idempotency_record (scope, idem_key, status, response, created_at, updated_at, expires_at)
VALUES ('fixture', :person || '/key', 'COMPLETED', '{"email":"' || :'email' || '"}', now(), now(),
        now() + interval '1 day');
INSERT INTO inbox_item (recipient_id, kind, subject, target_type, target_id, dedupe_key,
                        occurred_at, created_at)
VALUES (:person, 'ROUND_OPENED', 'An exam', 'EXAM_ROUND', 1, 'fixture', now(), now());

INSERT INTO review_card (learner_id, card_type, language, card_key, surface, meaning, note,
    search_text, deck_kind, state, due_at, stability, difficulty, reps, lapses, learning_step,
    scheduled_days, created_at, updated_at, version)
VALUES (:learner, 'WORD', 'en', 'word', 'word', 'meaning', 'note of ' || :'name', 'word', 'OWN',
    'NEW', now(), 0, 0, 0, 0, 0, 0, now(), now(), 1)
RETURNING id AS card \gset
INSERT INTO review_card_source (card_id, learner_id, sentence, youtube_video_id, segment_start_ms,
                                segment_end_ms, created_at)
VALUES (:card, :learner, 'I am ' || :'name', 'markervideo', 0, 1, now());
INSERT INTO review_log (learner_id, card_id, client_review_id, card_type, word, rating,
    state_before, state_after, reviewed_at, study_date, elapsed_days, scheduled_days, due_after,
    duration_ms, algorithm_version, schedule_before, version_after)
VALUES (:learner, :card, 'c1', 'WORD', 'word', 'GOOD', 'NEW', 'NEW', now(), current_date, 0, 0,
    now(), 1, 'v', '{}', 1);
INSERT INTO video_practice_answer (learner_id, youtube_video_id, language, exercise_kind,
    segment_start_ms, segment_end_ms, sentence, typed_text, correct_count, total_count, score,
    answered_at, study_date, outcome, context)
VALUES (:learner, 'markervideo', 'en', 'DICTATION', 0, 1, 'sentence',
    :'name', 0, 0, 0, now(), current_date, 'FINE', 'SELF_STUDY')
RETURNING id AS answer \gset
INSERT INTO video_practice_blank (answer_id, position, start_offset, end_offset, expected, typed,
                                  is_correct)
VALUES (:answer, 0, 0, 1, 's', :'name', FALSE);
INSERT INTO video_note (learner_id, youtube_video_id, at_ms, body, created_at, updated_at)
VALUES (:learner, 'markervideo', 0, 'note of ' || :'name', now(), now());
INSERT INTO video_source (youtube_video_id, learner_count, created_at, updated_at)
VALUES ('markervideo', 1, now(), now())
ON CONFLICT (youtube_video_id) DO UPDATE SET learner_count = video_source.learner_count + 1;
INSERT INTO video_library_entry (learner_id, youtube_video_id, title, last_opened_at, created_at,
                                 updated_at)
VALUES (:learner, 'markervideo', 'A video', now(), now(), now());
INSERT INTO video_study_day (learner_id, study_date, watched_ms, created_at, updated_at)
VALUES (:learner, current_date, 1, now(), now());
INSERT INTO practice_study_day (learner_id, study_date) VALUES (:learner, current_date);
INSERT INTO video_transcript_request_usage (user_id, usage_day, requests)
VALUES (:person, current_date, 1);
INSERT INTO video_translation_request_usage (user_id, usage_day, requests)
VALUES (:person, current_date, 1);
INSERT INTO video_transcript_translation (transcript_id, target_language, engine, segments,
                                          created_at, contributed_by_learner_id)
VALUES (900000 + :person, 'vi', 'BROWSER_ON_DEVICE', '[]', now(), :learner);
INSERT INTO mistake_item (learner_id, source, item_key, kind, search_text, created_at)
VALUES (:person, 'VIDEO', 'sentence', 'SENTENCE', 'said ' || :'name', now())
RETURNING id AS mistake \gset
INSERT INTO mistake_event (item_id, learner_id, event_key, correct, answer, occurred_at,
                           key_may_show)
VALUES (:mistake, :person, 'e1', FALSE, jsonb_build_array(CAST(:'name' AS text)), now(), TRUE);
INSERT INTO review_game_best (learner_id, round_id, best_score, updated_at)
VALUES (:person, 900000, 3, now());
INSERT INTO review_game_run (learner_id, round_id, client_run_id, score, played_at)
VALUES (:person, 900000, 'r1', 3, now());
INSERT INTO self_study_set (learner_id, title, subject, exam_text, questions, next_question_number,
                            version, created_at, updated_at, activity_at)
VALUES (:person, 'Set of ' || :'name', 'Maths', 'by ' || :'name', '[]', 1, 1, now(), now(), now())
RETURNING id AS own_set \gset
INSERT INTO self_study_run (set_id, learner_id, client_run_id, practised_at, recorded_at)
VALUES (:own_set, :person, 'run', now(), now())
RETURNING id AS run \gset
INSERT INTO self_study_run_answer (run_id, position, question_id, typed, mark, is_known)
VALUES (:run, 0, '1', :'name', 'WRONG', FALSE);
INSERT INTO self_study_run_choice (run_id, position, choice_id)
VALUES (:run, 0, '1');
INSERT INTO self_study_mock (set_id, learner_id, client_attempt_id, settings, questions, answers,
                             started_at)
VALUES (:own_set, :person, 'mock', '{}', '[]', '[]', now());
INSERT INTO media (owner_id, object_key, status, content_type, size_bytes, created_at)
VALUES (:person, 'media/' || :person || '/fixture', 'READY', 'image/png', 1, now())
RETURNING id AS picture \gset
INSERT INTO media_ref (media_id, owner_module, owner_type, owner_id, field)
VALUES (:picture, 'assessment', 'PRACTICE_SET', :own_set, 'PROMPT');
INSERT INTO question_set_share (question_set_id, user_id, created_at)
VALUES (:shared_exam, :person, now());
INSERT INTO live_challenge_ticket (token_hash, challenge_id, person_id, role, expires_at)
VALUES (md5('l' || :person), 900000, :person, 'PLAYER', now() + interval '1 minute');
