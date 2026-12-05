alter table accounts drop constraint ck_accounts_role;
alter table accounts add constraint ck_accounts_role check (role in ('PARENT', 'TEACHER', 'ADMIN'));
