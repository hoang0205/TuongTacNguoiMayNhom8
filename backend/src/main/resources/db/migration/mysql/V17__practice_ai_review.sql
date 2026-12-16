alter table practice_lessons add column ai_request varchar(40);
alter table practice_lessons add column ai_hints longtext;
alter table practice_lessons add column reviewed_version integer;
alter table practice_lessons add column reviewed_at datetime(6);
alter table practice_lessons add column reviewed_by varchar(255);
