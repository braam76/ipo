create table resource (
    id bigint generated always as identity primary key,
    name varchar(70) not null check (trim(name) <> ''),
    kind varchar(30) not null check (kind in ('Материал','Рабочее время','Оборудование')),
    unit varchar(8) not null check (trim(unit) <> ''),
    archived boolean not null default false
);
create unique index resource_name on resource (lower(name));

create table visit (
    id bigint primary key,
    started_at timestamp not null,
    client text not null,
    master text not null,
    service text not null
);

create table usage_revision (
    id bigint generated always as identity primary key,
    visit_id bigint not null references visit,
    revision integer not null check (revision > 0),
    reason text not null,
    created_at timestamptz not null default now(),
    unique (visit_id, revision),
    check (revision = 1 or trim(reason) <> '')
);

create table usage_line (
    revision_id bigint not null references usage_revision,
    resource_id bigint not null references resource,
    amount numeric(18,6) not null check (amount > 0),
    primary key (revision_id, resource_id)
);
create index usage_by_resource on usage_line (resource_id);
