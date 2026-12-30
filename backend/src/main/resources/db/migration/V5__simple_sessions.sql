-- Sign-in now uses a normal server session, and password reset by email was removed.
DROP TABLE IF EXISTS password_reset_token;
ALTER TABLE app_user DROP COLUMN IF EXISTS token_version;
