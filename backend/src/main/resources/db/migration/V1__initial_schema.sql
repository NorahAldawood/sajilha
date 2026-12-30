-- Sajjilha initial schema.
-- Flyway runs this once per database and records it in flyway_schema_history.
-- Never edit an applied migration: add V2__..., V3__... instead.

-- ---------------------------------------------------------------- users
create table app_user (
    id                 bigserial primary key,
    email              varchar(254),                       -- null for guest accounts
    password_hash      varchar(100),                       -- null for guest accounts
    display_name       varchar(100),
    role               varchar(10)  not null check (role in ('USER', 'GUEST')),
    token_version      integer      not null default 0,     -- bump to invalidate every issued token
    created_at         timestamptz  not null default now(),
    last_active_at     timestamptz  not null default now(),
    check (role = 'GUEST' or (email is not null and password_hash is not null))
);
create unique index ux_app_user_email on app_user (lower(email));
create index ix_app_user_role_last_active on app_user (role, last_active_at);

create table password_reset_token (
    id          bigserial primary key,
    user_id     bigint      not null references app_user (id) on delete cascade,
    token_hash  varchar(64) not null unique,                -- SHA-256 hex; the raw token is never stored
    expires_at  timestamptz not null,
    used_at     timestamptz,
    created_at  timestamptz not null default now()
);
create index ix_reset_token_user on password_reset_token (user_id);

-- ---------------------------------------------------------------- planning
create table plan (
    id                  bigserial primary key,
    owner_id            bigint       not null references app_user (id) on delete cascade,
    name                varchar(100) not null,
    university          varchar(150),
    term                varchar(60),
    working_days        varchar(70)  not null default 'SUNDAY,MONDAY,TUESDAY,WEDNESDAY,THURSDAY',
    pref_start_minute   integer check (pref_start_minute between 0 and 1440),
    pref_end_minute     integer check (pref_end_minute between 0 and 1440),
    days_off            varchar(70)  not null default '',
    max_gap_minutes     integer check (max_gap_minutes >= 0),
    strict_days_off     boolean      not null default false,
    strict_time_window  boolean      not null default false,
    term_start          date,
    term_end            date,
    created_at          timestamptz  not null default now(),
    updated_at          timestamptz  not null default now(),
    version             integer      not null default 0,
    check (pref_start_minute is null or pref_end_minute is null or pref_start_minute < pref_end_minute),
    check (term_start is null or term_end is null or term_start <= term_end)
);
create index ix_plan_owner on plan (owner_id);

create table course (
    id            bigserial primary key,
    plan_id       bigint       not null references plan (id) on delete cascade,
    code          varchar(20)  not null,
    name          varchar(150) not null,
    credit_hours  integer      not null check (credit_hours between 0 and 12),
    created_at    timestamptz  not null default now(),
    constraint ux_course_plan_code unique (plan_id, code)
);
create index ix_course_plan on course (plan_id);

create table section (
    id              bigserial primary key,
    course_id       bigint      not null references course (id) on delete cascade,
    section_number  varchar(20) not null,
    crn             varchar(20),
    instructor      varchar(100),
    status          varchar(10) not null default 'OPEN' check (status in ('OPEN', 'CLOSED')),
    constraint ux_section_course_number unique (course_id, section_number)
);
create index ix_section_course on section (course_id);

create table meeting_time (
    id            bigserial primary key,
    section_id    bigint      not null references section (id) on delete cascade,
    day_of_week   varchar(9)  not null check (day_of_week in
                      ('SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY')),
    start_minute  integer     not null,
    end_minute    integer     not null,
    location      varchar(60),
    check (start_minute >= 0 and end_minute <= 1440 and start_minute < end_minute)
);
create index ix_meeting_section on meeting_time (section_id);

create table saved_schedule (
    id          bigserial primary key,
    plan_id     bigint      not null references plan (id) on delete cascade,
    label       varchar(60) not null,
    kind        varchar(10) not null default 'PLANNED' check (kind in ('PLANNED', 'FINAL')),
    score       integer,
    selected    boolean     not null default false,
    created_at  timestamptz not null default now()
);
create index ix_saved_schedule_plan on saved_schedule (plan_id);
-- at most one selected schedule per plan, enforced by the database itself
create unique index ux_saved_schedule_one_selected on saved_schedule (plan_id) where selected;

create table saved_schedule_section (
    schedule_id  bigint not null references saved_schedule (id) on delete cascade,
    section_id   bigint not null references section (id) on delete cascade,
    primary key (schedule_id, section_id)
);
create index ix_saved_schedule_section_section on saved_schedule_section (section_id);

-- ---------------------------------------------------------------- registration assistant
create table registration_session (
    id            bigserial primary key,
    plan_id       bigint      not null references plan (id) on delete cascade,
    schedule_id   bigint      references saved_schedule (id) on delete set null,
    status        varchar(12) not null check (status in ('ACTIVE', 'COMPLETED')),
    started_at    timestamptz not null default now(),
    completed_at  timestamptz,
    version       integer     not null default 0
);
create index ix_registration_session_plan on registration_session (plan_id);
create unique index ux_registration_one_active on registration_session (plan_id) where status = 'ACTIVE';

-- Items keep a snapshot of the course/section text so the history survives later edits.
create table registration_item (
    id                      bigserial primary key,
    session_id              bigint       not null references registration_session (id) on delete cascade,
    position                integer      not null,
    status                  varchar(20)  not null check (status in ('PENDING', 'NEEDS_ALTERNATIVE', 'REGISTERED', 'SKIPPED')),
    course_id               bigint       references course (id) on delete set null,
    planned_section_id      bigint       references section (id) on delete set null,
    final_section_id        bigint       references section (id) on delete set null,
    course_code             varchar(20)  not null,
    course_name             varchar(150) not null,
    credit_hours            integer      not null,
    planned_section_number  varchar(20),
    planned_crn             varchar(20),
    final_section_number    varchar(20),
    final_crn               varchar(20),
    alternative_tier        varchar(2)   check (alternative_tier in ('P1', 'P2')),
    updated_at              timestamptz  not null default now(),
    constraint ux_registration_item_position unique (session_id, position)
);
create index ix_registration_item_session on registration_item (session_id);
