begin;

alter table public.users
    add column if not exists blocked_until timestamptz;

-- Existing blocked accounts have no expiration and remain permanently blocked.
alter table public.banners drop constraint if exists banners_id_check;

commit;
