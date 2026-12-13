CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER' CHECK (role IN ('CUSTOMER', 'ADMIN')),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    image_url   VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(200)  NOT NULL,
    description    TEXT,
    price          NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    stock_quantity INT           NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    image_url      VARCHAR(500),
    category_id    BIGINT REFERENCES categories (id) ON DELETE SET NULL,
    rating         NUMERIC(2, 1) NOT NULL DEFAULT 0,
    num_reviews    INT           NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_products_created_at ON products (created_at DESC);

CREATE TABLE orders (
    id                    BIGSERIAL PRIMARY KEY,
    user_id               BIGINT REFERENCES users (id) ON DELETE SET NULL,
    order_number          VARCHAR(50)    NOT NULL UNIQUE,
    status                VARCHAR(20)    NOT NULL DEFAULT 'PLACED'
        CHECK (status IN ('PLACED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED')),
    subtotal              NUMERIC(10, 2) NOT NULL,
    shipping_cost         NUMERIC(10, 2) NOT NULL DEFAULT 0,
    tax                   NUMERIC(10, 2) NOT NULL DEFAULT 0,
    discount              NUMERIC(10, 2) NOT NULL DEFAULT 0,
    total                 NUMERIC(10, 2) NOT NULL,
    promo_code            VARCHAR(50),
    shipping_first_name   VARCHAR(100),
    shipping_last_name    VARCHAR(100),
    shipping_email        VARCHAR(100),
    shipping_phone        VARCHAR(30),
    shipping_address      VARCHAR(255),
    shipping_city         VARCHAR(100),
    shipping_state        VARCHAR(100),
    shipping_postal_code  VARCHAR(20),
    shipping_country      VARCHAR(100),
    shipping_method       VARCHAR(50)    NOT NULL DEFAULT 'Standard',
    payment_method        VARCHAR(30)    NOT NULL CHECK (payment_method IN ('STRIPE', 'COD')),
    payment_status        VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
        CHECK (payment_status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')),
    stripe_session_id     VARCHAR(255) UNIQUE,
    stripe_payment_intent VARCHAR(255),
    cart_key              VARCHAR(80),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_orders_user ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_created_at ON orders (created_at DESC);
CREATE INDEX idx_orders_pending_stripe ON orders (created_at)
    WHERE payment_method = 'STRIPE' AND payment_status = 'PENDING';

CREATE TABLE order_items (
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT         NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id    BIGINT REFERENCES products (id) ON DELETE SET NULL,
    product_name  VARCHAR(200)   NOT NULL,
    product_image VARCHAR(500),
    price         NUMERIC(10, 2) NOT NULL,
    quantity      INT            NOT NULL DEFAULT 1 CHECK (quantity > 0)
);
CREATE INDEX idx_order_items_order ON order_items (order_id);

CREATE TABLE reviews (
    id          BIGSERIAL PRIMARY KEY,
    product_id  BIGINT      NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    rating      INT         NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT unique_review UNIQUE (product_id, user_id)
);
