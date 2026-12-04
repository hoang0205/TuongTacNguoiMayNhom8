alter table practice_lessons add column status varchar(10) default 'ASSIGNED' not null;
alter table practice_lessons add column focus_tag varchar(40);
alter table practice_lessons add column assigned_at datetime(6);
alter table practice_lessons add column updated_at datetime(6);

update practice_lessons set assigned_at = created_at, updated_at = created_at;
alter table practice_lessons modify column updated_at datetime(6) not null;
