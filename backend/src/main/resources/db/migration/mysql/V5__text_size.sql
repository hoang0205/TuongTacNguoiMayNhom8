-- Text size in three steps instead of the large-text switch (F05).
-- Keep in step with db/migration/h2/V5__text_size.sql.
-- large_text stays and follows text_size, so older app versions still read the setting.

alter table profile_settings add column text_size varchar(10) not null default 'MEDIUM';
update profile_settings set text_size = 'LARGE' where large_text = 1;
