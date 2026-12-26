-- Disposable PostgreSQL database only. Never run this fixture on Supabase.
-- Run fixture.sql, then the migration, then this file in the same session.
set role anon;
do $$
begin
  begin
    perform * from public.fitness_preferences;
    raise exception 'anonymous read succeeded';
  exception when insufficient_privilege then null;
  end;
  begin
    insert into public.fitness_preferences values ('00000000-0000-0000-0000-000000000001', 'en');
    raise exception 'anonymous insert succeeded';
  exception when insufficient_privilege then null;
  end;
end $$;
reset role;
set role authenticated;
set request.jwt.claim.sub = '00000000-0000-0000-0000-000000000001';
insert into public.fitness_preferences values (auth.uid(), null);
update public.fitness_preferences set preferred_language = 'te';
do $$
begin
  if (select count(*) from public.fitness_preferences where preferred_language = 'te') <> 1 then
    raise exception 'owner read or update failed';
  end if;
  begin
    insert into public.fitness_preferences values ('00000000-0000-0000-0000-000000000002', 'en');
    raise exception 'cross-account insert succeeded';
  exception when insufficient_privilege then null;
  end;
  begin
    update public.fitness_preferences set user_id = '00000000-0000-0000-0000-000000000002';
    raise exception 'owner reassignment succeeded';
  exception when insufficient_privilege then null;
  end;
  begin
    delete from public.fitness_preferences;
    raise exception 'client deletion succeeded';
  exception when insufficient_privilege then null;
  end;
end $$;
set request.jwt.claim.sub = '00000000-0000-0000-0000-000000000002';
do $$
begin
  if exists (select from public.fitness_preferences) then
    raise exception 'cross-account read succeeded';
  end if;
  update public.fitness_preferences set preferred_language = 'en';
  if found then raise exception 'cross-account update succeeded'; end if;
end $$;
reset role;
