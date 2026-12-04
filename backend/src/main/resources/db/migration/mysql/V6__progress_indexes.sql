create index ix_answers_profile_assistance_time on answers (profile_id, assistance, created_at);
create index ix_answers_profile_question_first on answers (profile_id, question_id, version, created_at, id);
create index ix_submissions_profile_lesson on submissions (profile_id, lesson_id, id);
