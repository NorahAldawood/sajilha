-- Which courses the student has ticked for schedule generation.
-- Unticked courses stay in the plan (with their sections) but are left out of every generated schedule.
alter table course add column included boolean not null default true;
