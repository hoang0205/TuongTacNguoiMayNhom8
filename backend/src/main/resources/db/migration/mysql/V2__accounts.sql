-- Login accounts stored in the database instead of in code (F02).
-- Keep in step with db/migration/h2/V2__accounts.sql.
-- No rows here: demo accounts are created by DemoData so no password hash is committed to Git.

create table accounts (
    id bigint not null auto_increment,
    username varchar(64) not null,
    password_hash varchar(100) not null,
    display_name varchar(100),
    role varchar(20) not null,
    enabled bit not null,
    created_at datetime(6) not null,
    primary key (id),
    constraint uk_accounts_username unique (username),
    constraint ck_accounts_role check (role in ('PARENT', 'TEACHER'))
) engine=InnoDB;
