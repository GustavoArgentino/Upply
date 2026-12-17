create table app_user (
    id          uuid primary key default gen_random_uuid(),
    google_sub  text not null unique,
    email       text not null,
    name        text,
    picture_url text,
    created_at  timestamptz not null default now()
);

create table profile (
    user_id              uuid primary key references app_user(id) on delete cascade,
    age_range            text,
    education            text,
    course               text,
    interests            text[] not null default '{}',
    experience           text,
    seeking              text[] not null default '{}',
    selection            text,
    has_resume           text,
    resume_knowledge     text,
    interview_ready      text,
    difficulties         text[] not null default '{}',
    skills               text[] not null default '{}',
    learn_now            text[] not null default '{}',
    goal                 text,
    extra                jsonb not null default '{}'::jsonb,
    onboarding_completed boolean not null default false,
    updated_at           timestamptz not null default now()
);

create table resume (
    id           uuid primary key default gen_random_uuid(),
    user_id      uuid not null references app_user(id) on delete cascade,
    title        text not null,
    template     text not null default 'classico',
    accent_color text not null default '#861BEE',
    content      jsonb not null default '{}'::jsonb,
    updated_at   timestamptz not null default now()
);
create index resume_user_idx on resume(user_id);

create table saved_job (
    id          uuid primary key default gen_random_uuid(),
    user_id     uuid not null references app_user(id) on delete cascade,
    external_id text not null,
    title       text not null,
    company     text,
    location    text,
    url         text not null,
    source      text,
    saved_at    timestamptz not null default now(),
    unique (user_id, external_id)
);

create table progress_event (
    id         uuid primary key default gen_random_uuid(),
    user_id    uuid not null references app_user(id) on delete cascade,
    kind       text not null check (kind in ('module','checklist','interview','test')),
    ref        text not null,
    payload    jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);
create index progress_user_idx on progress_event(user_id, created_at desc);
