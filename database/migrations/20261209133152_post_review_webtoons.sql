create table public.post_review_webtoons (
    post_id bigint not null references public.posts(id) on delete cascade,
    webtoon_id text not null references public.webtoons(id) on delete cascade,
    position smallint not null check (position between 0 and 9),
    primary key(post_id, webtoon_id)
);
create index post_review_webtoons_webtoon_idx on public.post_review_webtoons(webtoon_id, post_id);
insert into public.post_review_webtoons(post_id, webtoon_id, position)
select id, webtoon_id, 0 from public.posts where category = 'REVIEW' and webtoon_id is not null;
alter table public.post_review_webtoons enable row level security;
revoke all on public.post_review_webtoons from anon, authenticated;
