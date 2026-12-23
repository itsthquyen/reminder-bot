-- Nơi xem thời tiết của người dùng. Để trống thì dùng Hà Nội.
alter table app_user add column place_name varchar(120);
alter table app_user add column place_lat double precision;
alter table app_user add column place_lon double precision;
