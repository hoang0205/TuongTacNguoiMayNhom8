-- Baseline: the three tables Hibernate generated before Flyway was introduced.
-- Keep in step with db/migration/h2/V1__baseline.sql.

create table learner_profiles (
    id varchar(255) not null,
    owner varchar(255) not null,
    name varchar(255),
    description varchar(255),
    simulated bit not null,
    primary key (id)
) engine=InnoDB;

create table submissions (
    id bigint not null auto_increment,
    profile_id varchar(255) not null,
    request_id varchar(255) not null,
    lesson_id varchar(255),
    mode varchar(255),
    assistance varchar(255),
    created_at datetime(6),
    payload longtext,
    result longtext,
    primary key (id),
    constraint uk_submissions_profile_request unique (profile_id, request_id)
) engine=InnoDB;

create table answers (
    id bigint not null auto_increment,
    profile_id varchar(255),
    question_id varchar(255),
    version integer not null,
    skill varchar(255),
    level varchar(255),
    mode varchar(255),
    assistance varchar(255),
    correct bit not null,
    created_at datetime(6),
    submission_id bigint,
    primary key (id)
) engine=InnoDB;
