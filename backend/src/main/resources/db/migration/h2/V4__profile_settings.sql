-- Editable profile fields and per-profile settings (F04, F05).
-- Keep in step with db/migration/mysql/V4__profile_settings.sql.
-- Only settings the app really applies are stored: large text, read-aloud and the learning goal.

alter table learner_profiles add column avatar varchar(20);
alter table learner_profiles add column age_group varchar(10);
alter table learner_profiles add column created_at timestamp(6) with time zone;

create table profile_settings (
    profile_id varchar(255) not null,
    large_text boolean not null,
    tts_enabled boolean not null,
    goal_skill varchar(20),
    goal_level varchar(20),
    updated_at timestamp(6) with time zone not null,
    version integer not null,
    primary key (profile_id),
    constraint fk_profile_settings_profile foreign key (profile_id) references learner_profiles (id)
);

insert into profile_settings (profile_id, large_text, tts_enabled, goal_skill, goal_level, updated_at, version)
select id, false, true, null, null, current_timestamp, 0 from learner_profiles;
