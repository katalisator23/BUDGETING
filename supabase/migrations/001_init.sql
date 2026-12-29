-- NeracaKu Supabase PostgreSQL Schema Migration (001_init.sql)
-- Double-entry bookkeeping with BIGINT minor units, append-only journal, balance trigger, and strict RLS.

create extension if not exists "pgcrypto";

create table if not exists accounts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  code text not null,
  name text not null,
  type text not null check (type in ('ASSET','LIABILITY','EQUITY','INCOME','EXPENSE')),
  subtype text not null check (subtype in ('CASH','BANK','EWALLET','PAYLATER','INVESTMENT','FIXED','CONTRA_ASSET','RECEIVABLE','LOAN','OTHER')),
  currency text not null default 'IDR',
  allow_negative boolean not null default false,
  include_in_liquid_nw boolean not null default true,
  is_active boolean not null default true,
  tax_code_spt text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists categories (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  account_id uuid not null unique references accounts(id) on delete cascade,
  name text not null,
  cashflow_group text not null check (cashflow_group in ('ACTIVE_INC','PASSIVE_INC','FIXED_EXP','VAR_EXP','DISCRETIONARY'))
);

create table if not exists journal_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  entry_date date not null,
  description text not null,
  source text not null check (source in ('MANUAL','RECURRING','IMPORT','AI','DEPRECIATION','REVERSAL')),
  status text not null default 'POSTED' check (status in ('POSTED','VOIDED')),
  reverses_entry_id uuid references journal_entries(id),
  import_fingerprint text unique,
  created_at timestamptz not null default now()
);

create table if not exists journal_lines (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  entry_id uuid not null references journal_entries(id) on delete restrict,
  account_id uuid not null references accounts(id) on delete restrict,
  direction text not null check (direction in ('DR','CR')),
  amount_minor bigint not null check (amount_minor > 0),
  currency text not null default 'IDR',
  fx_rate_to_idr numeric(18,6) not null default 1.0,
  amount_idr_minor bigint not null check (amount_idr_minor > 0),
  goal_id uuid,
  debt_id uuid,
  asset_id uuid
);

create table if not exists debts (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  liability_account_id uuid not null references accounts(id),
  name text not null,
  principal_original_minor bigint not null,
  annual_rate_bps integer not null,
  tenor_months integer not null,
  due_day integer not null check (due_day between 1 and 28),
  kind text not null check (kind in ('SHORT','LONG','KPR','PAYLATER')),
  start_date date not null,
  monthly_admin_fee_minor bigint not null default 0,
  is_floating boolean not null default false
);

create table if not exists debt_schedules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  debt_id uuid not null references debts(id) on delete cascade,
  month_index integer not null,
  due_date date not null,
  principal_minor bigint not null,
  interest_minor bigint not null,
  admin_fee_minor bigint not null default 0,
  paid_entry_id uuid references journal_entries(id)
);

create table if not exists assets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  asset_account_id uuid not null references accounts(id),
  name text not null,
  asset_class text not null,
  cost_basis_minor bigint not null,
  salvage_minor bigint not null default 0,
  useful_life_months integer not null default 0,
  depr_method text not null default 'NONE',
  tax_code_spt text not null default ''
);

create table if not exists price_snapshots (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  asset_id uuid not null references assets(id) on delete cascade,
  as_of_date date not null,
  price_minor bigint not null,
  currency text not null default 'IDR'
);

create table if not exists goals (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  asset_account_id uuid not null references accounts(id),
  name text not null,
  icon text not null default 'Savings',
  target_minor bigint not null,
  due_date date not null,
  completion_mode text not null check (completion_mode in ('CONSUMPTION','CAPITALIZE_ASSET')),
  status text not null default 'ACTIVE' check (status in ('ACTIVE','REALIZED'))
);

create table if not exists net_worth_snapshots (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  period_month text not null,
  total_assets_minor bigint not null,
  total_liabilities_minor bigint not null,
  liquid_net_worth_minor bigint not null,
  total_net_worth_minor bigint not null,
  savings_total_minor bigint not null,
  unique (user_id, period_month)
);

-- Trigger to enforce balanced journal entries (sum(DR_idr) = sum(CR_idr))
create or replace function enforce_journal_balance()
returns trigger as $$
declare
  total_dr bigint;
  total_cr bigint;
begin
  select coalesce(sum(amount_idr_minor), 0) into total_dr
    from journal_lines where entry_id = new.entry_id and direction = 'DR';
  select coalesce(sum(amount_idr_minor), 0) into total_cr
    from journal_lines where entry_id = new.entry_id and direction = 'CR';
  if total_dr <> total_cr then
    raise exception 'Unbalanced journal entry %: DR % <> CR %', new.entry_id, total_dr, total_cr;
  end if;
  return new;
end;
$$ language plpgsql;

create constraint trigger trg_journal_balance
after insert or update on journal_lines
deferrable initially deferred
for each row execute function enforce_journal_balance();

-- Enable Row Level Security on all tables
do $$
declare tbl text;
begin
  for tbl in select unnest(array[
    'accounts','categories','journal_entries','journal_lines','debts',
    'debt_schedules','assets','price_snapshots','goals','net_worth_snapshots'
  ]) loop
    execute format('alter table %I enable row level security;', tbl);
    execute format('create policy %I_owner on %I using (auth.uid() = user_id) with check (auth.uid() = user_id);', tbl, tbl);
  end loop;
end $$;
