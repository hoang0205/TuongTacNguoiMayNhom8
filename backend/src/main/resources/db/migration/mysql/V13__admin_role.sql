alter table accounts drop check ck_accounts_role,
    add constraint ck_accounts_role check (role in ('PARENT', 'TEACHER', 'ADMIN'));
