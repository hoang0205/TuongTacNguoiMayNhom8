create table practice_lessons (
    id varchar(255) primary key,
    profile_id varchar(255) not null,
    created_at datetime(6) not null,
    content_json longtext not null,
    constraint fk_practice_lessons_profile foreign key (profile_id) references learner_profiles(id)
) engine=InnoDB;

create index ix_practice_lessons_profile on practice_lessons(profile_id);
