-- Reduce-motion setting (F16) and soft-archive flag for learner profiles (F27).
-- Keep in step with db/migration/h2/V6__hci_and_archive.sql.

alter table profile_settings add column reduce_motion tinyint(1) not null default 0;
alter table learner_profiles add column archived tinyint(1) not null default 0;
