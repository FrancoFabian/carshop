create table if not exists shopping_cart (
    id uuid primary key,
    owner_id varchar(128) not null,
    version bigint not null default 0,
    applied_coupon_code varchar(64),
    applied_coupon_discount_type varchar(16),
    applied_coupon_discount_value integer,
    applied_coupon_min_subtotal_amount_cents bigint,
    applied_coupon_valid_from timestamp with time zone,
    applied_coupon_valid_until timestamp with time zone,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint uk_shopping_cart_owner_id unique (owner_id)
);

create table if not exists shopping_cart_item (
    id uuid primary key,
    cart_id uuid not null,
    product_id varchar(64) not null,
    quantity integer not null,
    currency varchar(3) not null,
    product_title varchar(255) not null,
    product_brand varchar(255),
    product_model varchar(255),
    product_image_url varchar(1024),
    price_1_amount_cents bigint not null,
    price_especial_amount_cents bigint,
    price_descuento_amount_cents bigint,
    price_lista_amount_cents bigint,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_shopping_cart_item_cart
        foreign key (cart_id) references shopping_cart (id) on delete cascade,
    constraint uk_shopping_cart_item_cart_product unique (cart_id, product_id),
    constraint ck_shopping_cart_item_quantity_positive check (quantity > 0),
    constraint ck_shopping_cart_item_quantity_max check (quantity <= 50)
);

create index if not exists idx_shopping_cart_item_cart_id on shopping_cart_item (cart_id);
create index if not exists idx_shopping_cart_item_product_id on shopping_cart_item (product_id);

create table if not exists shopping_coupon (
    id uuid primary key,
    code varchar(64) not null,
    discount_type varchar(16) not null,
    discount_value integer not null,
    min_subtotal_amount_cents bigint not null default 0,
    valid_from timestamp with time zone,
    valid_until timestamp with time zone,
    active boolean not null default true,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint uk_shopping_coupon_code unique (code),
    constraint ck_shopping_coupon_discount_value_positive check (discount_value > 0),
    constraint ck_shopping_coupon_min_subtotal_positive check (min_subtotal_amount_cents >= 0)
);
