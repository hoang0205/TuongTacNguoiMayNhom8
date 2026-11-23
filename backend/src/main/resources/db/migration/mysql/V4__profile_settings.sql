-- Editable profile fields and per-profile settings (F04, F05).
-- Keep in step with db/migration/h2/V4__profile_settings.sql.
-- Only settings the app really applies are stored: large text, read-aloud and the learning goal.

alter table learner_profiles
    add column avatar varchar(20),
    add column age_group varchar(10),
    add column created_at datetime(6);

create table profile_settings (
    profile_id varchar(255) not null,
    large_text bit not null,
    tts_enabled bit not null,
    goal_skill varchar(20),
    goal_level varchar(20),
    updated_at datetime(6) not null,
    version integer not null,
    primary key (profile_id),
    constraint fk_profile_settings_profile foreign key (profile_id) references learner_profiles (id)
) engine=InnoDB;

insert into profile_settings (profile_id, large_text, tts_enabled, goal_skill, goal_level, updated_at, version)
select id, 0, 1, null, null, current_timestamp(6), 0 from learner_profiles;
