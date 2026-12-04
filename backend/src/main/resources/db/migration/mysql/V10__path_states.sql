create table path_states (
    profile_id varchar(255) primary key,
    state_json longtext not null,
    content_version varchar(80) not null,
    updated_at datetime(6) not null,
    version integer not null,
    constraint fk_path_states_profile foreign key (profile_id) references learner_profiles(id)
) engine=InnoDB;
