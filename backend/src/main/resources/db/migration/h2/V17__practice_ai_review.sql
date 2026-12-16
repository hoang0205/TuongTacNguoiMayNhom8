alter table practice_lessons add column ai_request varchar(40);
alter table practice_lessons add column ai_hints clob;
alter table practice_lessons add column reviewed_version integer;
alter table practice_lessons add column reviewed_at timestamp(6) with time zone;
alter table practice_lessons add column reviewed_by varchar(255);
