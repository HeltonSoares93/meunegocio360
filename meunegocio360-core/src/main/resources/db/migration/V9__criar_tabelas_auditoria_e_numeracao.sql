CREATE TABLE contador_numeracao (
    empresa_id UUID NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    ultimo_numero INTEGER NOT NULL,
    CONSTRAINT pk_contador_numeracao PRIMARY KEY (empresa_id, tipo),
    CONSTRAINT fk_contador_numeracao_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT ck_contador_numeracao_ultimo_numero CHECK (ultimo_numero >= 0)
);

CREATE TABLE registro_auditoria (
    id UUID NOT NULL,
    empresa_id UUID NOT NULL,
    entidade VARCHAR(30) NOT NULL,
    entidade_id UUID NOT NULL,
    acao VARCHAR(40) NOT NULL,
    usuario_id UUID NOT NULL,
    ocorrido_em TIMESTAMPTZ NOT NULL,
    detalhe VARCHAR(300) NULL,
    CONSTRAINT pk_registro_auditoria PRIMARY KEY (id),
    CONSTRAINT fk_registro_auditoria_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_registro_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);

CREATE INDEX idx_registro_auditoria_entidade
    ON registro_auditoria (empresa_id, entidade, entidade_id, ocorrido_em);

CREATE OR REPLACE FUNCTION bloquear_alteracao_registro_auditoria()
RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'registro_auditoria é append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_registro_auditoria_append_only
BEFORE UPDATE OR DELETE ON registro_auditoria
FOR EACH ROW EXECUTE FUNCTION bloquear_alteracao_registro_auditoria();
