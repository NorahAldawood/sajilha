-- The plan form no longer asks for term dates, a gap limit or a strict days-off filter.
alter table plan drop column if exists term_start;
alter table plan drop column if exists term_end;
alter table plan drop column if exists max_gap_minutes;
alter table plan drop column if exists strict_days_off;
