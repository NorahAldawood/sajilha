-- Schedule builder: the section a student picked for a course (pick_rank = 0)
-- and her backup sections in order (1, 2, …). NULL = not picked.
ALTER TABLE section ADD COLUMN pick_rank integer CHECK (pick_rank >= 0);
