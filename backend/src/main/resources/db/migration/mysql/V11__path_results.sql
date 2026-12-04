create table path_results (
    id bigint auto_increment primary key,
    profile_id varchar(255) not null,
    client_id varchar(128) character set utf8mb4 collate utf8mb4_bin not null,
    item_id varchar(160) not null,
    session_index integer not null,
    session_base_number integer,
    session_inserted bit,
    step varchar(10) not null,
    strand varchar(2) not null,
    observation varchar(4) not null,
    transfer bit not null,
    error_type varchar(10),
    example varchar(160),
    fluency_score integer not null,
    `day` bigint not null,
    created_at datetime(6) not null,
    constraint fk_path_results_profile foreign key (profile_id) references learner_profiles(id),
    constraint uk_path_results_profile_client unique (profile_id, client_id)
) engine=InnoDB;

create index ix_path_results_profile_day on path_results(profile_id, `day`);
create index ix_path_results_profile_session on path_results(profile_id, session_index);
