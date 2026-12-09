-- Apply before starting the backend version that supports post images.
create table public.post_images (
    id uuid primary key,
    post_id bigint not null references public.posts(id) on delete cascade,
    position smallint not null check (position between 0 and 2),
    content_type text not null check (content_type in ('image/jpeg', 'image/png')),
    data bytea not null check (octet_length(data) between 1 and 2097152),
    created_at timestamptz not null default now()
);
create index post_images_post_position_idx on public.post_images(post_id, position);
alter table public.post_images enable row level security;
revoke all on public.post_images from anon, authenticated;
