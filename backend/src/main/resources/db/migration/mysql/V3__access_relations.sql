-- Who may see a learner profile (F03): caregivers through caregiver_profiles, teachers through the classes they teach.
-- Keep in step with db/migration/h2/V3__access_relations.sql.
-- learner_profiles.owner stays as the account that created the profile; access is decided by these tables.

create table caregiver_profiles (
    id bigint not null auto_increment,
    account_id bigint not null,
    profile_id varchar(255) not null,
    primary key (id),
    constraint uk_caregiver_profiles unique (account_id, profile_id),
    constraint fk_caregiver_profiles_account foreign key (account_id) references accounts (id),
    constraint fk_caregiver_profiles_profile foreign key (profile_id) references learner_profiles (id)
) engine=InnoDB;

create table classes (
    id bigint not null auto_increment,
    name varchar(100) not null,
    teacher_account_id bigint not null,
    created_at datetime(6) not null,
    primary key (id),
    constraint fk_classes_teacher foreign key (teacher_account_id) references accounts (id)
) engine=InnoDB;

create table class_members (
    id bigint not null auto_increment,
    class_id bigint not null,
    profile_id varchar(255) not null,
    primary key (id),
    constraint uk_class_members unique (class_id, profile_id),
    constraint fk_class_members_class foreign key (class_id) references classes (id),
    constraint fk_class_members_profile foreign key (profile_id) references learner_profiles (id)
) engine=InnoDB;

-- Existing owners become caregivers. Databases upgraded straight from V1 have no accounts yet at this point;
-- DemoData links those profiles after it creates the demo accounts.
insert into caregiver_profiles (account_id, profile_id)
select a.id, p.id from learner_profiles p join accounts a on a.username = p.owner;
