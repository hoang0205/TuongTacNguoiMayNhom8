create table path_states (
    profile_id varchar(255) primary key,
    state_json clob not null,
    content_version varchar(80) not null,
    updated_at timestamp(6) with time zone not null,
    version integer not null,
    constraint fk_path_states_profile foreign key (profile_id) references learner_profiles(id)
);
