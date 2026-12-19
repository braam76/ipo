-- Схема reservio_course отделена от public с данными лабораторных работ.
create table enterprise (
    id bigint generated always as identity primary key,
    name varchar(120) not null check (trim(name) <> ''),
    address varchar(200) not null check (trim(address) <> ''),
    active boolean not null default true,
    created_at timestamptz not null default now()
);

create table account (
    id bigint generated always as identity primary key,
    enterprise_id bigint not null references enterprise,
    login varchar(64) not null unique check (trim(login) <> ''),
    password_hash varchar(60) not null,
    full_name varchar(120) not null check (trim(full_name) <> ''),
    active boolean not null default true
);

create table resource (
    id bigint generated always as identity primary key,
    enterprise_id bigint not null references enterprise,
    name varchar(70) not null check (trim(name) <> ''),
    kind varchar(30) not null check (kind in ('Материал','Рабочее время','Оборудование')),
    unit varchar(8) not null check (trim(unit) <> ''),
    archived boolean not null default false,
    unique (enterprise_id, id)
);
create unique index resource_name on resource (enterprise_id, lower(name));

create table template (
    id bigint generated always as identity primary key,
    enterprise_id bigint not null references enterprise,
    name varchar(100) not null check (trim(name) <> ''),
    archived boolean not null default false,
    version integer not null default 0,
    unique (enterprise_id, id)
);
create unique index template_name on template (enterprise_id, lower(name));

-- Парные внешние ключи запрещают связывать данные разных предприятий.
create table resource_norm (
    enterprise_id bigint not null,
    template_id bigint not null,
    resource_id bigint not null,
    quantity numeric(18,6) not null check (quantity > 0),
    primary key (template_id, resource_id),
    foreign key (enterprise_id, template_id) references template(enterprise_id, id) on delete cascade,
    foreign key (enterprise_id, resource_id) references resource(enterprise_id, id)
);
create index norms_by_resource on resource_norm(resource_id);

create table visit (
    id bigint generated always as identity primary key,
    enterprise_id bigint not null references enterprise,
    name varchar(150) not null check (trim(name) <> ''),
    visit_date date not null,
    template_id bigint,
    comment varchar(500) not null default '',
    version integer not null default 0,
    unique (enterprise_id, id),
    foreign key (enterprise_id, template_id) references template(enterprise_id, id)
);
create index visit_by_date on visit(enterprise_id, visit_date, id);

create table resource_usage (
    enterprise_id bigint not null,
    visit_id bigint not null,
    resource_id bigint not null,
    norm_quantity numeric(18,6) check (norm_quantity > 0),
    actual_quantity numeric(18,6) not null check (actual_quantity > 0 or (norm_quantity is not null and actual_quantity = 0)),
    primary key (visit_id, resource_id),
    foreign key (enterprise_id, visit_id) references visit(enterprise_id, id) on delete cascade,
    foreign key (enterprise_id, resource_id) references resource(enterprise_id, id)
);
create index usage_by_resource on resource_usage(resource_id);
