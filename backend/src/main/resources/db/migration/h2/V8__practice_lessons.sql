create table practice_lessons (
    id varchar(255) primary key,
    profile_id varchar(255) not null,
    created_at timestamp(6) with time zone not null,
    content_json clob not null,
    constraint fk_practice_lessons_profile foreign key (profile_id) references learner_profiles(id)
);

create index ix_practice_lessons_profile on practice_lessons(profile_id);
