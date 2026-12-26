-- Apply only after the previous application's clients and sessions are retired.
-- The first table holds no medical data. No client-side deletion or owner changes.
create table public.fitness_preferences (
  user_id uuid primary key references auth.users(id) on delete cascade,
  preferred_language text check (
    preferred_language is null or length(btrim(preferred_language)) between 1 and 64
  )
);

alter table public.fitness_preferences enable row level security;
revoke all on public.fitness_preferences from public, anon, authenticated;
grant select, insert (user_id, preferred_language), update (preferred_language)
  on public.fitness_preferences to authenticated;

create policy preferences_select_own on public.fitness_preferences
  for select to authenticated using (user_id = (select auth.uid()));
create policy preferences_insert_own on public.fitness_preferences
  for insert to authenticated with check (user_id = (select auth.uid()));
create policy preferences_update_own on public.fitness_preferences
  for update to authenticated using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));
