# Personal data: map and requests for a copy or deletion

There is no self-service screen yet, so an administrator answers these requests: a deletion with
**Delete account** on the Users screen, a copy by script. This page is the map of what is held, the
decisions, and the procedure. It is not legal advice.

Scripts: `build-logic/scripts/ops/personal-data/`. `PersonalDataErasureTest` runs them on a
disposable database, deletes through the API as well, and fails when a table or a user column is
missing from the [table map](#table-map). Each module does its part of a deletion in an
`AccountDataEraser`, all in one transaction: a new table or user column is added there, to
`erase-account.sql` and to the map.

## 1. What is held

| Data | Why | Kept today | Who sees it |
| --- | --- | --- | --- |
| Name, email, status | account, class lists, results | until erased by hand | the person, teachers of their classes and exams, administrators |
| Password hash, Google or other provider subject and email | sign-in | until erased by hand | nobody (database only) |
| Live sessions (token hashes) | stay signed in | purged within 15 min of expiry (refresh token: 30 days) | the person, administrators |
| Sign-in history: time, IP address, browser | security | **for ever** | administrators |
| Verification and reset token hashes (an address change also holds the new address) | account mail | **for ever** (tokens stop working after 30 or 15 min) | database only |
| Account mail queue (encrypted address, name, code) | deliver mail | payload cleared when the job ends; row removed after 1 day | database only |
| Audit and security events (account id, action; no name or address) | accountability | **for ever**; `TRELLIS_AUDIT_RETENTION` is only shown on screen, no job deletes | administrators |
| Administrator actions with a typed reason | accountability | **for ever** | administrators |
| Exam papers, typed answers, scores, teacher comments | teaching | **for ever** | the student (when released), the teacher |
| IP address and browser on exam papers | exam integrity | cleared 12 months after the round closes | the teacher |
| Keyed device hash on timed exams | one person per browser | **for ever** | the teacher (that a device was shared), database |
| Guest of an exam link: name, email, token hash | sit without account | cleared after 12 months; guests who never started are deleted after 1 day | the teacher |
| Cards, reviews, notes, video library, practice answers, streak days, mistakes, own question sets | self study | **for ever** | the person |
| Lesson progress, live challenge points | teaching | **for ever** | the student, the teacher |
| Classes, posts, question banks, exams, lessons, courses | teaching | **for ever** | owner, their students, people a set is shared with |
| Feedback sent from the app (kind, text, page path without query, UI language) | fix problems | **for ever** | administrators |
| Notifications (may hold a student's name) | inbox | **for ever** | the recipient |
| Pictures (object storage, S3 or Cloudflare R2) | questions and answers | unused ones deleted after 1 day, unfinished uploads after 1 hour | whoever can see the content, by short signed link |
| Outbox events (ids; a student's name in two notices; a saved word and its sentence) | delivery | published rows 7 days; `FAILED` rows until an operator acts | database, Kafka consumers |
| Stored replies of repeated requests (can hold name and email) | safe retries | until expiry, purged hourly | database only |
| Rate-limit counters (Redis, keyed hashes) | abuse control | minutes to hours | nobody |

**Application logs** hold account ids and request paths, not names, addresses or query strings. How
long they are kept is set by the host, not by this code. The web host's own logs (Cloudflare, with
observability on) see IP addresses and full URLs, which include what an administrator typed in a
search box.

**Kafka** topics keep the event payloads above for the broker's retention time.

**In the browser** (web repo): the encrypted session cookie (30 days), an exam device cookie, a guest
key cookie per exam link (400 days); in local storage a sign-in hint, the id of the account that owns
the local data, interface preferences, pending unsent work, and **a guest's name and email per exam
link, which is never cleared**; video study data in IndexedDB, cleared on sign-out. Voice
recordings for shadowing stay in memory, are never uploaded, and are dropped after 30 minutes at most.

**Outside services that receive data**

| Service | What it gets |
| --- | --- |
| Google sign-in | that the person signs in here; we get subject, name, email |
| SMTP provider | address, name, verification link or reset code |
| Object storage (R2 or S3) | pictures people upload |
| Cloudflare (web hosting) | all web traffic: IP address, requests |
| YouTube (embedded player, thumbnails) | the viewer's IP address and browser, straight from the browser |
| Hugging Face (in-browser speech model download) | the viewer's IP address |
| jsDelivr (`cdn.jsdelivr.net`, the ONNX runtime of listening mode, loaded beside the model) | the viewer's IP address |
| Browser's own translator and voices | text being studied; some browsers use their maker's servers |
| Supadata, Apify (captions, availability) | YouTube video ids only |
| Translation models (Gemini, Anthropic or OpenAI, by configuration) | public video transcripts only |
| AI workers we run | saved words with their sentence; video titles and text |

No analytics or error-reporting service is in the code.

## 2. Decisions

**OWNER** marks a choice the owner has to confirm. The button and the scripts do the recommended
default.

| Question | Default | Reason |
| --- | --- | --- |
| Delete the account row? | **OWNER.** No: anonymise it (`Deleted account`, no address, disabled) | scores, audit and class history point at its id |
| Student's papers in a teacher's gradebook | **OWNER.** Keep scores and choice answers; erase typed answers and the teacher's comments | the gradebook is the teacher's record; free text can identify |
| Teacher's classes with students | **OWNER.** Archive classes, close open rounds, cancel scheduled ones, live challenges and unfinished lessons, retire exam links | students keep their results; nothing runs without a teacher |
| Teacher's banks, exams, lessons, posts, courses, shares of their exams | **OWNER.** Keep, under `Deleted account`; delete by hand on request after reading them | students and colleagues depend on them; they may still mention the teacher |
| Public videos and their transcripts | Keep | shared cache, not about a person |
| Live game results | Keep, anonymised | other players' standings |
| Audit and security events | **OWNER.** Keep | ids only; needed to show what was done |
| Free-text reasons about the person (suspension, grading, voiding) | **OWNER.** Erase the text, keep who did what and when | may name them; keep instead if a dispute is open |
| Sign-in history | **OWNER.** Clear IP and browser, keep times | |
| Mistake notebook and cards | Delete | only the person's |
| Feedback the person sent | Delete | only the person's words |
| Uploaded pictures | **OWNER.** Delete those only the person's own sets use; keep those in teaching content | others may use them |
| Free text written by others (post, reminder, class name) | Read by hand: the script lists where the name or address still appears | cannot be edited safely by a rule |
| Time limit | **OWNER.** Confirm receipt within 3 days, finish within 30; shorten if the law that applies says so (not checked) | |
| Backups: how long, and who can restore | **OWNER.** Database dumps are kept 7 days and 4 weeks, deleted pictures 30 days ([delivery](../architecture/delivery.md#backups)) | erased data lives in them until they expire |

## 3. Procedure

**Check who is asking.** The request must come from, or be confirmed from, the address of the
account: write to that address with a one-time code and have it sent back. For a Google account, the
same Google address. Never ask for identity documents. A school or parent asking for a student is an
**OWNER** decision. Refuse when you cannot confirm, and say how to try again.

**Record** in a register kept outside the database and its backups: a reference, the account id (guest
requests: the exam guest ids), copy or deletion, when received, how checked, when done, by whom. No
name or address.

**Run** on a machine that may reach the production database, with `psql`. Take `user_id` from the
administration screen. `operator_id` is your own account id.

A copy:

```bash
psql "$DB_URL" -v user_id=123 -f build-logic/scripts/ops/personal-data/export-account.sql > account-123.json
```

Send it to the checked address only, then delete your file. Pictures are listed by storage key;
download them from the bucket and attach them. A teacher's authored content is listed by title.
Administrators' notes are left out (**OWNER**).

Deletion:

1. Offer the copy first: after deletion it cannot be made.
2. Where others may have written the person's name or address (a teacher, a student of many
   classes), run the dry run of `erase-account.sql` below and read `still_mentions` **before**
   deleting: the button does not list these, and afterwards the script can no longer find them.
3. In the administration screen open the account and choose **Delete account** (permission
   `user:delete`), then type the account's address to confirm. An account that never confirmed its
   address, never signed in and owns nothing is removed with its row. Any other is anonymised by the
   defaults of section 2, including closing a teacher's classes and rounds. The button refuses your
   own account, the last active administrator, recovery and service accounts, and an account already
   deleted. Nothing undoes it.
4. Do steps 6 and 7 of the script procedure, and note the request reference in the register: the
   button records who deleted which account, not the reference.

By script, when the button cannot be used (it also needs a suspended account and refuses every
administrator):

1. Offer the copy first, as above.
2. In the administration screen **suspend** the account. That ends every session. It refuses your
   own account, the last administrator and recovery accounts.
3. Dry run, and read the account line, the counts and `still_mentions`:

   ```bash
   psql "$DB_URL" -v user_id=123 -v operator_id=1 -v request_ref=PD-2027-004 \
     -f build-logic/scripts/ops/personal-data/erase-account.sql
   ```

4. If it lists classes, rounds, live challenges or lessons, tell the owner of the deployment (and,
   where possible, hand the classes to another teacher first), then add `-v close_teaching=1`.
5. Repeat with `-v apply=1`. It is one transaction. Running it again changes nothing.
6. Within a day the application deletes the unused pictures. In Google's account page the person
   can remove this application; with an external identity provider (Keycloak), delete the user there
   too, or the next sign-in creates a new empty account.
7. Answer (below) from your own mail, then complete the register.

The script refuses unknown accounts, service accounts, administrators, a missing administrator as
operator, and, with `apply=1`, an account that is not suspended.

**Guests** of exam links have no account. Confirm the address, then:

```bash
psql "$DB_URL" -v email=person@example.test -f build-logic/scripts/ops/personal-data/export-guest.sql > guest.json
psql "$DB_URL" -v email=person@example.test -v operator_id=1 -v request_ref=PD-2027-005 \
  -f build-logic/scripts/ops/personal-data/erase-guest.sql   # then again with -v apply=1
```

The browser they used keeps their name and address until they clear the site's data; say so.

**Backups.** A restore brings erased data back. After any restore, before opening the application,
go through the register: delete each erased account again (button or script); for guests the
restored rows are found by the guest ids in the register.

**Answer**, in the person's language:

> We received your request (reference PD-…) and confirmed it from your address. [Your data is
> attached. / Your account has been deleted: you can no longer sign in, and your name, address,
> sign-in links and study data are removed.] We keep scores in your teachers' records without your
> name, and security records that hold only an account number. Copies in backups disappear within
> [N] days, and we will delete again anything a restore brings back. Reply if you have questions or
> disagree.

## 4. What a privacy page must state

- What is collected (section 1), including IP address and browser at sign-in and during exams, and a
  keyed device identifier for timed exams.
- Who sees it: teachers see the names, answers and results of their students; administrators see
  accounts, sign-in history and audit records.
- The outside services of section 1, and that they may process data outside the person's country.
- The retention periods of section 1, saying plainly which have no end today.
- How to ask for a copy or deletion, how identity is checked, and the time limit.
- What deletion keeps: anonymised scores and game results, teaching content, audit and security
  records; backups until they expire.
- That guests' name and address are cleared after 12 months, and stay in their own browser.
- That voice recordings are never uploaded.

## Table map

Actions: `DELETE` removes the person's rows, `ANONYMISE` keeps the row without what identifies,
`KEEP` leaves it, `NONE` holds nothing about a person. User columns that are `learner_id` in the
video, review and study-day tables are `video_learner` ids.

| Table | User columns | Action | Note |
| --- | --- | --- | --- |
| audit_event | actor_id | KEEP | ids only |
| auth_method_setting | updated_by | KEEP | administrator |
| auth_method_setting_history | changed_by | KEEP | administrator |
| caption_provider_key | saved_by | KEEP | administrator |
| caption_source_change | changed_by | KEEP | administrator |
| caption_source_policy | updated_by | KEEP | administrator |
| caption_source_reservation | | NONE | |
| caption_source_setting | | NONE | |
| caption_source_usage | | NONE | |
| class_post | author_id | KEEP | teacher content |
| course | owner_id | KEEP | teacher content |
| exam_attempt | student_id, guest_id | KEEP | score record |
| exam_attempt_answer | | ANONYMISE | typed text erased |
| exam_attempt_binding | recovery_granted_by | ANONYMISE | device and session cleared |
| exam_attempt_event | | ANONYMISE | address and browser cleared |
| exam_device_event | student_id, guest_id, actor_id | ANONYMISE | device, session, reason |
| exam_device_lock | student_id, guest_id | DELETE | |
| exam_grade | graded_by | ANONYMISE | reason |
| exam_grade_item | | ANONYMISE | comment |
| exam_release | released_by | KEEP | |
| exam_round | owner_id | KEEP | stopped for a teacher |
| exam_round_class | | NONE | |
| exam_round_event | actor_id, student_id, guest_id | ANONYMISE | reason |
| exam_round_guest | email | ANONYMISE | guest script |
| exam_round_link | created_by | KEEP | retired for a teacher |
| exam_round_participant | student_id, guest_id | ANONYMISE | alias |
| exam_round_reminder | sent_by, recipient_ids | KEEP | ids; teacher's text |
| exam_round_student | student_id | KEEP | rows never started are removed while the round can still run |
| idempotency_record | | DELETE | the person's stored replies |
| identity_mail_job | | DELETE | |
| inbox_item | recipient_id | DELETE | others' notices naming them are renamed |
| live_challenge | owner_id | KEEP | cancelled if unfinished |
| live_challenge_answer | student_id | KEEP | game result |
| live_challenge_player | student_id | KEEP | game result |
| live_challenge_question | | NONE | |
| live_challenge_ticket | person_id | DELETE | |
| mail_setting | updated_by | KEEP | administrator |
| media | owner_id | KEEP | unused pictures are purged by the application |
| media_ref | owner_id | ANONYMISE | references of own practice sets removed; `owner_id` is the content row |
| mistake_event | learner_id | DELETE | |
| mistake_item | learner_id | DELETE | |
| mistake_paper | learner_id | KEEP | dates only; removing it rebuilds the notebook |
| notification | author_id, published_by | KEEP | administrator |
| notification_stats | | NONE | |
| notification_stats_counter | | NONE | |
| oauth_link_request | user_id, email | DELETE | |
| outbox_event | | DELETE | events about the person |
| permission | | NONE | |
| platform_maintenance | updated_by | KEEP | administrator |
| platform_seo | updated_by | KEEP | administrator |
| practice_study_day | learner_id | DELETE | |
| preview_session | user_id | DELETE | |
| processed_event | | NONE | event ids |
| question | owner_id | KEEP | teacher content |
| question_bank | owner_id | KEEP | teacher content |
| question_revision | | KEEP | teacher content |
| question_set | owner_id | KEEP | teacher content |
| question_set_revision | | KEEP | teacher content |
| question_set_revision_item | | NONE | |
| question_set_share | user_id | DELETE | shares received |
| review_card | learner_id | DELETE | |
| review_card_source | learner_id | DELETE | |
| review_game_best | learner_id | DELETE | |
| review_game_run | learner_id | DELETE | |
| review_log | learner_id | DELETE | |
| role | | NONE | |
| role_grant | user_id, granted_by | DELETE | |
| role_grant_removal | user_id, removed_by | DELETE | |
| role_permission | | NONE | |
| security_event | actor_id | KEEP | ids only |
| self_study_mock | learner_id | DELETE | |
| self_study_run | learner_id | DELETE | |
| self_study_run_answer | | DELETE | answers of own practice runs |
| self_study_run_choice | | DELETE | |
| self_study_set | learner_id | DELETE | |
| teaching_class | owner_id | KEEP | archived for a teacher |
| teaching_class_invite | created_by, accepted_by | KEEP | pending ones revoked for a teacher |
| teaching_class_member | student_id | ANONYMISE | the stay is ended |
| translation_provider_change | changed_by | KEEP | administrator |
| translation_provider_key | saved_by | KEEP | administrator |
| translation_provider_policy | updated_by | KEEP | administrator |
| translation_provider_setting | | NONE | |
| translation_provider_character_reservation | | NONE | |
| translation_provider_character_usage | | NONE | |
| translation_provider_token_usage | | NONE | |
| user_action_token | user_id | DELETE | |
| user_admin_action | user_id, actor_id | ANONYMISE | reason |
| user_credential | user_id | DELETE | |
| user_feedback | user_id | DELETE | |
| user_guide_preference | user_id | DELETE | |
| user_identity | user_id, email | DELETE | unlinks Google |
| user_session | user_id | DELETE | |
| user_session_history | user_id | ANONYMISE | address and browser cleared |
| users | email, display_name | ANONYMISE | |
| video_assignment | owner_id | KEEP | cancelled for a teacher |
| video_assignment_class | | NONE | |
| video_assignment_progress | student_id | KEEP | lesson results |
| video_assignment_reminder | sent_by, recipient_ids | KEEP | ids; teacher's text |
| video_assignment_sentence | student_id | KEEP | lesson results |
| video_learner | user_id | DELETE | |
| video_lesson | owner_id | KEEP | teacher content |
| video_lesson_revision | | KEEP | teacher content |
| video_library_entry | learner_id | DELETE | |
| video_note | learner_id | DELETE | |
| video_practice_answer | learner_id | DELETE | |
| video_practice_blank | | DELETE | typed blanks |
| video_source | | NONE | |
| video_study_day | learner_id | DELETE | |
| video_transcript | | NONE | |
| video_transcript_reading | | NONE | |
| video_transcript_request_usage | user_id | DELETE | |
| video_transcript_translation | contributed_by_learner_id | ANONYMISE | |
| video_translation_platform_usage | | NONE | |
| video_translation_request | | NONE | |
| video_translation_request_usage | user_id | DELETE | |
| word_meaning | | NONE | |
