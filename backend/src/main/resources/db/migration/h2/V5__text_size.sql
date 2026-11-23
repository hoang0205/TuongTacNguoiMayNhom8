-- Text size in three steps instead of the large-text switch (F05).
-- Keep in step with db/migration/mysql/V5__text_size.sql.
-- large_text stays and follows text_size, so older app versions still read the setting.

alter table profile_settings add column text_size varchar(10) default 'MEDIUM' not null;
update profile_settings set text_size = 'LARGE' where large_text = true;
