-- Reduce-motion setting (F16) and soft-archive flag for learner profiles (F27).
-- Keep in step with db/migration/mysql/V6__hci_and_archive.sql.

alter table profile_settings add column reduce_motion boolean default false not null;
alter table learner_profiles add column archived boolean default false not null;
