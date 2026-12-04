alter table practice_lessons add column status varchar(10) default 'ASSIGNED' not null;
alter table practice_lessons add column focus_tag varchar(40);
alter table practice_lessons add column assigned_at timestamp(6) with time zone;
alter table practice_lessons add column updated_at timestamp(6) with time zone;

update practice_lessons set assigned_at = created_at, updated_at = created_at;
alter table practice_lessons alter column updated_at set not null;
