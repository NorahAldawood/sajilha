-- Marks plans created by "Try with sample data", so the demo can be reset without touching
-- the student's own plans. A new migration instead of editing V1: V1 has already run on
-- every existing database, and Flyway refuses to run a migration whose contents changed.
alter table plan add column is_sample boolean not null default false;
