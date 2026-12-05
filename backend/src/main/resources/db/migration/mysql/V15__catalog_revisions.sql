create table lesson_catalog_revisions (
    lesson_id varchar(64) not null,
    edition integer not null,
    archived boolean not null,
    lesson_json longtext not null,
    primary key (lesson_id, edition)
) engine=InnoDB;
