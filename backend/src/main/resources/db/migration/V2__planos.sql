create table plans(
      id                UUID        PRIMARY KEY,
      name              varchar(80) not null,
      price_cents       bigint      not null,
      period_months     integer     not null,
      active            boolean     not null default true,
      created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
      updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

      constraint plans_price_cents_ck check (price_cents > 0),
      constraint plans_period_months_ck check (period_months in (1, 3, 12))
);