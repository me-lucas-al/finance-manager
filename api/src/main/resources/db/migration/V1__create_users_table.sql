CREATE TABLE users
(
    id            UUID                        NOT NULL DEFAULT gen_random_uuid(),
    email         VARCHAR(254)                NOT NULL,
    password_hash VARCHAR(255)                NOT NULL,
    name          VARCHAR(120)                NOT NULL,
    role          VARCHAR(20)                 NOT NULL,
    status        VARCHAR(30)                 NOT NULL,
    created_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uc_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'DISABLED'))
);

ALTER TABLE users ENABLE ROW LEVEL SECURITY;