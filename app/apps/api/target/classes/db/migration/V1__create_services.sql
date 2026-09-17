CREATE TABLE services(
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    environment VARCHAR(255) NOT NULL DEFAULT 'development',

    status VARCHAR(255) NOT NULL DEFAULT 'active',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT services_environment_check
        CHECK (environment IN ('development', 'staging', 'production')),

    CONSTRAINT services_status_check
        CHECK (status IN ('active', 'inactive', 'archived'))
);

-- Because updated_at does not automatically change when a row is updated, add a trigger if the database should manage it:

CREATE OR REPLACE FUNCTION update_services_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER services_updated_at_trigger
BEFORE UPDATE ON services
FOR EACH ROW
EXECUTE FUNCTION update_services_updated_at();