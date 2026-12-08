CREATE TABLE IF NOT EXISTS nfse_template (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    xml_dps CLOB NOT NULL,
    dps_data CLOB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_nfse_template_name UNIQUE (name)
);

ALTER TABLE nfse_template ADD COLUMN IF NOT EXISTS dps_data CLOB;
