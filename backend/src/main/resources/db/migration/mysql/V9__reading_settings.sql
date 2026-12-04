alter table profile_settings add column reading_speed varchar(10) default 'NORMAL' not null;
alter table profile_settings add column voice varchar(80);
alter table profile_settings add column session_length varchar(10) default 'FULL' not null;
alter table profile_settings add column adult_unlock_minutes integer default 10 not null;
