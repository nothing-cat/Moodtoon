begin;

create table public.activity_logs (
    id bigint generated always as identity primary key,
    actor_id uuid not null,
    actor_name text not null,
    actor_role text not null,
    action text not null,
    target_id text not null,
    created_at timestamptz not null default clock_timestamp()
);

alter table public.activity_logs enable row level security;
revoke all on table public.activity_logs from public, anon, authenticated;

commit;
