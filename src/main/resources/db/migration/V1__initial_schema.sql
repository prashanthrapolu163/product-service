-- ============================================================
-- V1: Initial Schema
-- Creates product, item, user, and role tables with indexes
-- ============================================================

-- Users table for authentication
CREATE TABLE users (
    user_id     BIGSERIAL PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    created_on 	TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Roles table
CREATE TABLE roles (
    role_id   SERIAL PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE
);

-- User-Role junction table
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id INT    NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- Refresh tokens table
CREATE TABLE refresh_tokens (
    token_id       BIGSERIAL PRIMARY KEY,
    refresh_token  VARCHAR(512) NOT NULL UNIQUE,
    user_id        BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    expiry_date    TIMESTAMP NOT NULL
);

-- Product table
CREATE TABLE product (
    product_id   BIGSERIAL     PRIMARY KEY,
    product_name VARCHAR(255)  NOT NULL,
    created_by   VARCHAR(100)  NOT NULL,
    created_on   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_by  VARCHAR(100),
    modified_on  TIMESTAMP
);

-- Item table
CREATE TABLE item (
    item_id    BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES product(product_id) ON DELETE CASCADE,
    quantity   INT NOT NULL CHECK (quantity >= 0)
);

-- ============================================================
-- Indexes for query performance
-- ============================================================
CREATE INDEX idx_product_name       ON product(product_name);
CREATE INDEX idx_product_created_on ON product(created_on);
CREATE INDEX idx_item_product_id    ON item(product_id);
CREATE INDEX idx_refresh_token      ON refresh_tokens(refresh_token);
CREATE INDEX idx_users_username     ON users(user_name);

-- ============================================================
-- Seed default roles
-- ============================================================
INSERT INTO roles (role_name) VALUES ('ROLE_USER'), ('ROLE_ADMIN');