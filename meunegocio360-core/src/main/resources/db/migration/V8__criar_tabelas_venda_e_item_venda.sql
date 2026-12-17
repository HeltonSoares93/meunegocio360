CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE TABLE venda (
    id UUID NOT NULL,
    empresa_id UUID NOT NULL,
    cliente_id UUID NOT NULL,
    numero INTEGER NULL,
    status VARCHAR(10) NOT NULL,
    data_venda DATE NOT NULL,
    observacao VARCHAR(500) NULL,
    total DECIMAL(12, 2) NOT NULL DEFAULT 0,
    confirmada_em TIMESTAMPTZ NULL,
    confirmada_por UUID NULL,
    cancelada_em TIMESTAMPTZ NULL,
    cancelada_por UUID NULL,
    motivo_cancelamento VARCHAR(300) NULL,
    criado_em TIMESTAMPTZ NOT NULL,
    atualizado_em TIMESTAMPTZ NOT NULL,
    versao BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_venda PRIMARY KEY (id),
    CONSTRAINT fk_venda_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_venda_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT fk_venda_confirmada_por FOREIGN KEY (confirmada_por) REFERENCES usuario (id),
    CONSTRAINT fk_venda_cancelada_por FOREIGN KEY (cancelada_por) REFERENCES usuario (id),
    CONSTRAINT uk_venda_empresa_numero UNIQUE (empresa_id, numero),
    CONSTRAINT ck_venda_status CHECK (status IN ('RASCUNHO', 'CONFIRMADA', 'CANCELADA')),
    CONSTRAINT ck_venda_total CHECK (total >= 0),
    CONSTRAINT ck_venda_confirmacao CHECK (
        (status = 'RASCUNHO' AND numero IS NULL AND confirmada_em IS NULL AND confirmada_por IS NULL)
        OR
        (status <> 'RASCUNHO' AND numero IS NOT NULL AND confirmada_em IS NOT NULL AND confirmada_por IS NOT NULL)
    ),
    CONSTRAINT ck_venda_cancelamento CHECK (
        status <> 'CANCELADA'
        OR (cancelada_em IS NOT NULL AND cancelada_por IS NOT NULL AND motivo_cancelamento IS NOT NULL)
    )
);

CREATE INDEX idx_venda_empresa_status_data ON venda (empresa_id, status, data_venda);
CREATE INDEX idx_venda_empresa_cliente ON venda (empresa_id, cliente_id);
CREATE INDEX idx_venda_empresa_data ON venda (empresa_id, data_venda);

CREATE TABLE item_venda (
    id UUID NOT NULL,
    empresa_id UUID NOT NULL,
    venda_id UUID NOT NULL,
    item_catalogo_id UUID NOT NULL,
    ordem SMALLINT NOT NULL,
    codigo VARCHAR(40) NULL,
    nome VARCHAR(150) NOT NULL,
    tipo VARCHAR(10) NOT NULL,
    unidade VARCHAR(6) NOT NULL,
    quantidade DECIMAL(9, 3) NOT NULL,
    preco_unitario DECIMAL(12, 2) NOT NULL,
    total DECIMAL(12, 2) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL,
    atualizado_em TIMESTAMPTZ NOT NULL,
    versao BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_item_venda PRIMARY KEY (id),
    CONSTRAINT fk_item_venda_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_item_venda_venda FOREIGN KEY (venda_id) REFERENCES venda (id) ON DELETE CASCADE,
    CONSTRAINT fk_item_venda_item_catalogo FOREIGN KEY (item_catalogo_id) REFERENCES item_catalogo (id),
    CONSTRAINT ck_item_venda_tipo CHECK (tipo IN ('PRODUTO', 'SERVICO')),
    CONSTRAINT ck_item_venda_ordem CHECK (ordem >= 0),
    CONSTRAINT ck_item_venda_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_item_venda_preco CHECK (preco_unitario >= 0),
    CONSTRAINT ck_item_venda_total CHECK (total >= 0)
);

CREATE INDEX idx_item_venda_empresa_item_catalogo ON item_venda (empresa_id, item_catalogo_id);
CREATE INDEX idx_item_venda_venda ON item_venda (venda_id);
