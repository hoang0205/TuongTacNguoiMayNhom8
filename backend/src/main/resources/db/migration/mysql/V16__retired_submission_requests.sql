create table retired_submission_requests (
    profile_id varchar(255) not null,
    request_id varchar(255) not null,
    primary key (profile_id, request_id),
    constraint fk_retired_submission_profile foreign key (profile_id) references learner_profiles(id) on delete cascade
) engine=InnoDB;
