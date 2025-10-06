#CATEGORIES
#langkah1
CREATE
EXTENSION IF NOT EXISTS pgcrypto;

#langkah2
CREATE TABLE categories
(
    id          UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    description TEXT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    deleted_at  TIMESTAMPTZ NULL
);

#langkah3
CREATE
OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at
= (NOW() AT TIME ZONE 'Asia/Jakarta');
RETURN NEW;
END;
$$
LANGUAGE plpgsql;

#langkah4
CREATE TRIGGER set_updated_at
    BEFORE UPDATE
    ON categories
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

#ITEM
#langkah1
CREATE
EXTENSION IF NOT EXISTS pgcrypto;

#langkah2
CREATE TABLE items
(
    id          UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    category_id UUID         NOT NULL REFERENCES categories (id) ON DELETE CASCADE,
    name        VARCHAR(255) NOT NULL,
    harga       INT          NOT NULL,
    stok        INT          NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    deleted_at  TIMESTAMPTZ NULL
);

#langkah3
CREATE
OR REPLACE FUNCTION update_items_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at
= (NOW() AT TIME ZONE 'Asia/Jakarta');
RETURN NEW;
END;
$$
LANGUAGE plpgsql;

#langkah4
CREATE TRIGGER trg_update_items_updated_at
    BEFORE UPDATE
    ON items
    FOR EACH ROW
    EXECUTE FUNCTION update_items_updated_at();

#CART
#langkah1
CREATE
EXTENSION IF NOT EXISTS pgcrypto;

#langkah2
CREATE TABLE carts
(
    id          UUID PRIMARY KEY     DEFAULT gen_random_uuid(),
    item_id     UUID        NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    jumlah      INT         NOT NULL,
    total_harga INT         NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT (NOW() AT TIME ZONE 'Asia/Jakarta'),
    deleted_at  TIMESTAMPTZ NULL
);

#langkah3
CREATE
OR REPLACE FUNCTION update_cart_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at
= (NOW() AT TIME ZONE 'Asia/Jakarta');
RETURN NEW;
END;
$$
LANGUAGE plpgsql;

#langkah4
CREATE TRIGGER trigger_update_cart_updated_at
    BEFORE UPDATE
    ON carts
    FOR EACH ROW
    EXECUTE FUNCTION update_cart_updated_at();
