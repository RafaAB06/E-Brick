-- ============================================================
-- SCRIPT SQL MONOLÍTICO HORRORROSO PARA SER EXECUTADO DE UMA VEZ
-- ============================================================


-- ============================================================
-- 1. EXTENSÃO PARA CRIPTOGRAFIA DAS SENHAS
-- ============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;


-- ============================================================
-- 2. TABELA: CATEGORIA
-- ============================================================

CREATE TABLE categoria (
    id_categoria BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL UNIQUE,
    descricao VARCHAR(255)
);


-- ============================================================
-- 3. TABELA: UNIDADE DE MEDIDA
-- ============================================================

CREATE TABLE unidade_medida (
    id_unidade BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sigla VARCHAR(10) NOT NULL UNIQUE,
    descricao VARCHAR(50) NOT NULL
);


-- ============================================================
-- 4. TABELA: PRODUTO
-- ============================================================

CREATE TABLE produto (
    id_produto BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nome VARCHAR(150) NOT NULL,
    descricao TEXT,

    id_categoria BIGINT NOT NULL,
    id_unidade BIGINT NOT NULL,

    preco_venda NUMERIC(12,2) NOT NULL
        CHECK (preco_venda >= 0),

    estoque_minimo NUMERIC(12,3) NOT NULL DEFAULT 0
        CHECK (estoque_minimo >= 0),

    ativo BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_produto_categoria
        FOREIGN KEY (id_categoria)
        REFERENCES categoria(id_categoria),

    CONSTRAINT fk_produto_unidade
        FOREIGN KEY (id_unidade)
        REFERENCES unidade_medida(id_unidade)
);


-- ============================================================
-- 5. TABELA: FORNECEDOR
-- ============================================================

CREATE TABLE fornecedor (
    id_fornecedor BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    razao_social VARCHAR(150) NOT NULL,
    nome_fantasia VARCHAR(150),

    cnpj VARCHAR(18) UNIQUE,

    telefone VARCHAR(20),
    email VARCHAR(150),

    endereco VARCHAR(200),
    cidade VARCHAR(100),
    estado CHAR(2),

    ativo BOOLEAN NOT NULL DEFAULT TRUE
);


-- ============================================================
-- 6. TABELA: CLIENTE (o documento fica em pessoa_fisica / pessoa_juridica)
-- ============================================================

CREATE TABLE cliente (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    tipo_pessoa VARCHAR(2) NOT NULL
        CHECK (tipo_pessoa IN ('PF', 'PJ')),

    nome VARCHAR(150) NOT NULL,

    telefone VARCHAR(20),
    email VARCHAR(150),

    endereco VARCHAR(200),
    cidade VARCHAR(100),
    estado CHAR(2),

    ativo BOOLEAN NOT NULL DEFAULT TRUE
);


-- ============================================================
-- 6.1. TABELA: PESSOA FISICA
-- ============================================================

CREATE TABLE pessoa_fisica (
    cpf CHAR(11) PRIMARY KEY
        CHECK (cpf ~ '^[0-9]{11}$'),

    cliente_id BIGINT NOT NULL UNIQUE,

    CONSTRAINT fk_pessoa_fisica_cliente
        FOREIGN KEY (cliente_id)
        REFERENCES cliente(id)
);


-- ============================================================
-- 6.2. TABELA: PESSOA JURIDICA
-- ============================================================

CREATE TABLE pessoa_juridica (
    cnpj CHAR(14) PRIMARY KEY
        CHECK (cnpj ~ '^[0-9]{14}$'),

    cliente_id BIGINT NOT NULL UNIQUE,

    CONSTRAINT fk_pessoa_juridica_cliente
        FOREIGN KEY (cliente_id)
        REFERENCES cliente(id)
);


-- ============================================================
-- 7. TABELA: PERMISSAO
-- ============================================================

CREATE TABLE permissao (
    id VARCHAR(64) PRIMARY KEY,
    nome VARCHAR(128) UNIQUE NOT NULL
);


-- ============================================================
-- 8. TABELA: USUARIO
-- ============================================================

CREATE TABLE usuario (
    id BIGSERIAL PRIMARY KEY,
    login VARCHAR(64) UNIQUE NOT NULL,
    senha VARCHAR(255) NOT NULL
);


-- ============================================================
-- 9. TABELA: USUARIO_PERMISSAO
-- ============================================================

CREATE TABLE usuario_permissao (
    usuario_id BIGINT REFERENCES usuario(id),
    permissao_id VARCHAR(64) REFERENCES permissao(id),

    PRIMARY KEY (usuario_id, permissao_id)
);


-- ============================================================
-- 10. TABELA: COMPRA
-- ============================================================

CREATE TABLE compra (
    id_compra BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_fornecedor BIGINT NOT NULL,
    id_usuario BIGINT NOT NULL,

    data_compra TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    status VARCHAR(20) NOT NULL DEFAULT 'ABERTA'
        CHECK (
            status IN (
                'ABERTA',
                'RECEBIDA',
                'CANCELADA'
            )
        ),

    observacao TEXT,

    CONSTRAINT fk_compra_fornecedor
        FOREIGN KEY (id_fornecedor)
        REFERENCES fornecedor(id_fornecedor),

    CONSTRAINT fk_compra_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuario(id)
);


-- ============================================================
-- 11. TABELA: ITEM_COMPRA
-- ============================================================

CREATE TABLE item_compra (
    id_item_compra BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_compra BIGINT NOT NULL,
    id_produto BIGINT NOT NULL,

    quantidade NUMERIC(12,3) NOT NULL
        CHECK (quantidade > 0),

    valor_unitario NUMERIC(12,2) NOT NULL
        CHECK (valor_unitario >= 0),

    desconto NUMERIC(12,2) NOT NULL DEFAULT 0
        CHECK (desconto >= 0),

    CONSTRAINT ck_item_compra_desconto
        CHECK (
            desconto <= quantidade * valor_unitario
        ),

    CONSTRAINT uk_item_compra_produto
        UNIQUE (id_compra, id_produto),

    CONSTRAINT fk_item_compra_compra
        FOREIGN KEY (id_compra)
        REFERENCES compra(id_compra),

    CONSTRAINT fk_item_compra_produto
        FOREIGN KEY (id_produto)
        REFERENCES produto(id_produto)
);


-- ============================================================
-- 12. TABELA: VENDA
-- ============================================================

CREATE TABLE venda (
    id_venda BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_cliente BIGINT,
    id_usuario BIGINT NOT NULL,

    data_venda TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    status VARCHAR(20) NOT NULL DEFAULT 'ABERTA'
        CHECK (
            status IN (
                'ABERTA',
                'FINALIZADA',
                'CANCELADA'
            )
        ),

    desconto NUMERIC(12,2) NOT NULL DEFAULT 0
        CHECK (desconto >= 0),

    CONSTRAINT fk_venda_cliente
        FOREIGN KEY (id_cliente)
        REFERENCES cliente(id),

    CONSTRAINT fk_venda_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuario(id)
);


-- ============================================================
-- 13. TABELA: ITEM_VENDA
-- ============================================================

CREATE TABLE item_venda (
    id_item_venda BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_venda BIGINT NOT NULL,
    id_produto BIGINT NOT NULL,

    quantidade NUMERIC(12,3) NOT NULL
        CHECK (quantidade > 0),

    valor_unitario NUMERIC(12,2) NOT NULL
        CHECK (valor_unitario >= 0),

    desconto NUMERIC(12,2) NOT NULL DEFAULT 0
        CHECK (desconto >= 0),

    CONSTRAINT ck_item_venda_desconto
        CHECK (
            desconto <= quantidade * valor_unitario
        ),

    CONSTRAINT uk_item_venda_produto
        UNIQUE (id_venda, id_produto),

    CONSTRAINT fk_item_venda_venda
        FOREIGN KEY (id_venda)
        REFERENCES venda(id_venda),

    CONSTRAINT fk_item_venda_produto
        FOREIGN KEY (id_produto)
        REFERENCES produto(id_produto)
);


-- ============================================================
-- 14. TABELA: PAGAMENTO
-- ============================================================

CREATE TABLE pagamento (
    id_pagamento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    id_venda BIGINT NOT NULL,

    forma_pagamento VARCHAR(30) NOT NULL
        CHECK (
            forma_pagamento IN (
                'DINHEIRO',
                'PIX',
                'CARTAO_CREDITO',
                'CARTAO_DEBITO',
                'BOLETO'
            )
        ),

    valor NUMERIC(12,2) NOT NULL
        CHECK (valor > 0),

    data_pagamento TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_pagamento_venda
        FOREIGN KEY (id_venda)
        REFERENCES venda(id_venda)
);


-- ============================================================
-- 15. INDICES
-- ============================================================

CREATE INDEX idx_produto_nome
ON produto(nome);

CREATE INDEX idx_cliente_nome
ON cliente(nome);

CREATE INDEX idx_fornecedor_razao
ON fornecedor(razao_social);

CREATE INDEX idx_compra_data
ON compra(data_compra);

CREATE INDEX idx_venda_data
ON venda(data_venda);

CREATE INDEX idx_produto_categoria
ON produto(id_categoria);

CREATE INDEX idx_produto_unidade
ON produto(id_unidade);

CREATE INDEX idx_compra_fornecedor
ON compra(id_fornecedor);

CREATE INDEX idx_compra_usuario
ON compra(id_usuario);

CREATE INDEX idx_item_compra_produto
ON item_compra(id_produto);

CREATE INDEX idx_venda_cliente
ON venda(id_cliente);

CREATE INDEX idx_venda_usuario
ON venda(id_usuario);

CREATE INDEX idx_item_venda_produto
ON item_venda(id_produto);

CREATE INDEX idx_pagamento_venda
ON pagamento(id_venda);

CREATE INDEX idx_usuario_permissao_permissao
ON usuario_permissao(permissao_id);

CREATE INDEX idx_compra_status_data
ON compra(status, data_compra);

CREATE INDEX idx_venda_status_data
ON venda(status, data_venda);

CREATE UNIQUE INDEX uq_usuario_login_lower
ON usuario(LOWER(login));

-- ============================================================
-- 16. FUNÇÃO DE LOGIN
-- ============================================================

CREATE OR REPLACE FUNCTION fn_autenticar_usuario(
    p_login VARCHAR,
    p_senha TEXT
)
RETURNS TABLE (
    id_usuario BIGINT,
    login VARCHAR,
    permissoes VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_id_usuario BIGINT;
BEGIN

    SELECT u.id
    INTO v_id_usuario
    FROM usuario u
    WHERE LOWER(u.login) = LOWER(p_login)
      AND u.senha = crypt(p_senha, u.senha)
    LIMIT 1;

    IF v_id_usuario IS NULL THEN
        RETURN;
    END IF;

    RETURN QUERY
    SELECT
        u.id,
        u.login,
        COALESCE(
            STRING_AGG(
                p.id,
                ', '
                ORDER BY p.id
            ),
            'SEM PERMISSAO'
        )::VARCHAR AS permissoes
    FROM usuario u

    LEFT JOIN usuario_permissao up
        ON up.usuario_id = u.id

    LEFT JOIN permissao p
        ON p.id = up.permissao_id

    WHERE u.id = v_id_usuario

    GROUP BY
        u.id,
        u.login;

END;
$$;


-- ============================================================
-- 17. FUNÇÃO PARA VERIFICAR PERMISSÃO
-- ============================================================

CREATE OR REPLACE FUNCTION fn_usuario_tem_permissao(
    p_id_usuario BIGINT,
    p_permissao VARCHAR
)
RETURNS BOOLEAN
LANGUAGE plpgsql
AS $$
DECLARE
    v_existe BOOLEAN;
BEGIN

    SELECT EXISTS (
        SELECT 1

        FROM usuario_permissao up

        JOIN permissao p
            ON p.id = up.permissao_id

        WHERE up.usuario_id = p_id_usuario
          AND p.id = p_permissao
    )
    INTO v_existe;

    RETURN v_existe;

END;
$$;


-- ============================================================
-- 18. PROCEDURES
-- ============================================================

-- ------------------------------------------------------------
-- finalizar venda
-- ------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_finalizar_venda(p_id_venda BIGINT)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_status    VARCHAR(20);
    v_desconto  NUMERIC(12,2);
    v_qtd_itens INTEGER;
    v_subtotal  NUMERIC(12,2);
    v_total     NUMERIC(12,2);
    v_pago      NUMERIC(12,2);
BEGIN
    SELECT status, desconto
      INTO v_status, v_desconto
      FROM venda
     WHERE id_venda = p_id_venda
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Venda % não encontrada.', p_id_venda;
    END IF;

    IF v_status <> 'ABERTA' THEN
        RAISE EXCEPTION 'Venda % não está ABERTA (status atual: %).', p_id_venda, v_status;
    END IF;

    SELECT COUNT(*),
           COALESCE(SUM(quantidade * valor_unitario - desconto), 0)
      INTO v_qtd_itens, v_subtotal
      FROM item_venda
     WHERE id_venda = p_id_venda;

    IF v_qtd_itens = 0 THEN
        RAISE EXCEPTION 'Venda % não possui itens.', p_id_venda;
    END IF;

    IF v_desconto > v_subtotal THEN
        RAISE EXCEPTION 'Desconto da venda (%) maior que o subtotal (%).', v_desconto, v_subtotal;
    END IF;

    v_total := v_subtotal - v_desconto;

    SELECT COALESCE(SUM(valor), 0)
      INTO v_pago
      FROM pagamento
     WHERE id_venda = p_id_venda;

    IF v_pago < v_total THEN
        RAISE EXCEPTION 'Pagamentos insuficientes na venda %: total %, pago %.',
            p_id_venda, v_total, v_pago;
    END IF;

    UPDATE venda SET status = 'FINALIZADA' WHERE id_venda = p_id_venda;
END;
$$;


-- ------------------------------------------------------------
-- receber compra
-- ------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_receber_compra(p_id_compra BIGINT)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_status VARCHAR(20);
BEGIN
    SELECT status INTO v_status
      FROM compra
     WHERE id_compra = p_id_compra
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Compra % não encontrada.', p_id_compra;
    END IF;

    IF v_status <> 'ABERTA' THEN
        RAISE EXCEPTION 'Compra % não está ABERTA (status atual: %).', p_id_compra, v_status;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM item_compra WHERE id_compra = p_id_compra) THEN
        RAISE EXCEPTION 'Compra % não possui itens.', p_id_compra;
    END IF;

    UPDATE compra SET status = 'RECEBIDA' WHERE id_compra = p_id_compra;
END;
$$;


-- ------------------------------------------------------------
-- cancelar venda
-- ------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_cancelar_venda(p_id_venda BIGINT)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_status VARCHAR(20);
BEGIN
    SELECT status
      INTO v_status
      FROM venda
     WHERE id_venda = p_id_venda
       FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Venda % não encontrada.', p_id_venda;
    END IF;

    IF v_status = 'CANCELADA' THEN
        RAISE EXCEPTION 'Venda % já está cancelada.', p_id_venda;
    END IF;

    UPDATE venda SET status = 'CANCELADA' WHERE id_venda = p_id_venda;
END;
$$;


-- ------------------------------------------------------------
-- cadastrar cliente
-- ------------------------------------------------------------
CREATE OR REPLACE PROCEDURE sp_cadastrar_cliente(
    p_tipo_pessoa VARCHAR,
    p_nome        VARCHAR,
    p_documento   VARCHAR,
    p_telefone    VARCHAR,
    p_email       VARCHAR,
    p_endereco    VARCHAR,
    p_cidade      VARCHAR,
    p_estado      CHAR,
    INOUT p_id_cliente BIGINT DEFAULT NULL
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_doc VARCHAR;
BEGIN
    IF p_tipo_pessoa NOT IN ('PF', 'PJ') THEN
        RAISE EXCEPTION 'Tipo de pessoa inválido: % (use PF ou PJ).', p_tipo_pessoa;
    END IF;

    v_doc := regexp_replace(COALESCE(p_documento, ''), '[^0-9]', '', 'g');

    IF p_tipo_pessoa = 'PF' AND length(v_doc) <> 11 THEN
        RAISE EXCEPTION 'CPF deve ter 11 dígitos.';
    ELSIF p_tipo_pessoa = 'PJ' AND length(v_doc) <> 14 THEN
        RAISE EXCEPTION 'CNPJ deve ter 14 dígitos.';
    END IF;

    INSERT INTO cliente (tipo_pessoa, nome, telefone, email, endereco, cidade, estado)
    VALUES (p_tipo_pessoa, p_nome, p_telefone, p_email, p_endereco, p_cidade, upper(p_estado))
    RETURNING id INTO p_id_cliente;

    IF p_tipo_pessoa = 'PF' THEN
        INSERT INTO pessoa_fisica (cpf, cliente_id) VALUES (v_doc, p_id_cliente);
    ELSE
        INSERT INTO pessoa_juridica (cnpj, cliente_id) VALUES (v_doc, p_id_cliente);
    END IF;
END;
$$;


-- ============================================================
-- 19. DADOS INICIAIS
-- ============================================================

-- ============================================================
-- 19.1. DADOS INICIAIS - CATEGORIAS
-- ============================================================

INSERT INTO categoria (
    nome,
    descricao
)

VALUES
(
    'Cimentos',
    'Cimentos e materiais relacionados'
),
(
    'Areia e Brita',
    'Areia, brita e agregados'
),
(
    'Tijolos e Blocos',
    'Tijolos e blocos para construção'
),
(
    'Tintas',
    'Tintas e complementos'
),
(
    'Ferramentas',
    'Ferramentas para construção'
);


-- ============================================================
-- 19.2. DADOS INICIAIS - UNIDADES
-- ============================================================

INSERT INTO unidade_medida (
    sigla,
    descricao
)

VALUES
(
    'UN',
    'Unidade'
),
(
    'KG',
    'Quilograma'
),
(
    'M',
    'Metro'
),
(
    'M2',
    'Metro quadrado'
),
(
    'M3',
    'Metro cúbico'
),
(
    'SC',
    'Saco'
);


-- ============================================================
-- 19.3. DADOS INICIAIS - PRODUTOS
-- ============================================================

INSERT INTO produto (
    codigo,
    nome,
    descricao,
    id_categoria,
    id_unidade,
    preco_venda,
    estoque_minimo
)

VALUES
(
    'CIM001',
    'Cimento CP II',
    'Cimento para construção',

    (
        SELECT id_categoria
        FROM categoria
        WHERE nome = 'Cimentos'
    ),

    (
        SELECT id_unidade
        FROM unidade_medida
        WHERE sigla = 'SC'
    ),

    38.90,
    20
),

(
    'ARE001',
    'Areia Média',
    'Areia média para construção',

    (
        SELECT id_categoria
        FROM categoria
        WHERE nome = 'Areia e Brita'
    ),

    (
        SELECT id_unidade
        FROM unidade_medida
        WHERE sigla = 'M3'
    ),

    120.00,
    5
),

(
    'TJO001',
    'Tijolo 6 Furos',
    'Tijolo cerâmico 6 furos',

    (
        SELECT id_categoria
        FROM categoria
        WHERE nome = 'Tijolos e Blocos'
    ),

    (
        SELECT id_unidade
        FROM unidade_medida
        WHERE sigla = 'UN'
    ),

    1.20,
    500
),

(
    'TIN001',
    'Tinta Acrílica 18L',
    'Tinta acrílica branca',

    (
        SELECT id_categoria
        FROM categoria
        WHERE nome = 'Tintas'
    ),

    (
        SELECT id_unidade
        FROM unidade_medida
        WHERE sigla = 'UN'
    ),

    289.90,
    5
),

(
    'FER001',
    'Furadeira',
    'Furadeira elétrica 500W',

    (
        SELECT id_categoria
        FROM categoria
        WHERE nome = 'Ferramentas'
    ),

    (
        SELECT id_unidade
        FROM unidade_medida
        WHERE sigla = 'UN'
    ),

    349.90,
    3
);


-- ============================================================
-- 19.4. DADOS INICIAIS - FORNECEDORES
-- ============================================================

INSERT INTO fornecedor (
    razao_social,
    nome_fantasia,
    cnpj,
    telefone,
    email,
    endereco,
    cidade,
    estado
)

VALUES
(
    'Distribuidora ConstruMais LTDA',
    'ConstruMais',
    '12.345.678/0001-90',
    '(49) 99999-1111',
    'contato@construmais.com.br',
    'Rua das Obras, 100',
    'São Miguel do Oeste',
    'SC'
),

(
    'Materiais Brasil LTDA',
    'Materiais Brasil',
    '98.765.432/0001-10',
    '(49) 98888-2222',
    'vendas@materiaisbrasil.com.br',
    'Avenida Brasil, 500',
    'Guaraciaba',
    'SC'
);


-- ============================================================
-- 19.5. DADOS INICIAIS - CLIENTES
-- ============================================================

INSERT INTO cliente (
    tipo_pessoa,
    nome,
    telefone,
    email,
    endereco,
    cidade,
    estado
)

VALUES
(
    'PF',
    'João da Silva',
    '(49) 99999-3333',
    'joao@email.com',
    'Rua A, 10',
    'Guaraciaba',
    'SC'
),

(
    'PF',
    'Maria Oliveira',
    '(49) 99999-4444',
    'maria@email.com',
    'Rua B, 20',
    'Princesa',
    'SC'
),

(
    'PJ',
    'Construtora Exemplo LTDA',
    '(49) 99999-5555',
    'contato@construtora.com',
    'Rua C, 30',
    'São Miguel do Oeste',
    'SC'
);


-- ============================================================
-- 19.6. DADOS INICIAIS - PESSOA FISICA
-- ============================================================

INSERT INTO pessoa_fisica (
    cpf,
    cliente_id
)

VALUES
(
    '12345678900',
    (
        SELECT id
        FROM cliente
        WHERE nome = 'João da Silva'
    )
),

(
    '98765432100',
    (
        SELECT id
        FROM cliente
        WHERE nome = 'Maria Oliveira'
    )
);


-- ============================================================
-- 19.7. DADOS INICIAIS - PESSOA JURIDICA
-- ============================================================

INSERT INTO pessoa_juridica (
    cnpj,
    cliente_id
)

VALUES
(
    '11222333000144',
    (
        SELECT id
        FROM cliente
        WHERE nome = 'Construtora Exemplo LTDA'
    )
);


-- ============================================================
-- 19.8. DADOS INICIAIS - PERMISSOES
-- ============================================================

INSERT INTO permissao (
    id,
    nome
)

VALUES
(
    'CADASTRAR_PRODUTO',
    'Cadastrar produtos'
),

(
    'EDITAR_PRODUTO',
    'Editar produtos'
),

(
    'EXCLUIR_PRODUTO',
    'Excluir produtos'
),

(
    'CADASTRAR_CLIENTE',
    'Cadastrar clientes'
),

(
    'EDITAR_CLIENTE',
    'Editar clientes'
),

(
    'CADASTRAR_FORNECEDOR',
    'Cadastrar fornecedores'
),

(
    'EDITAR_FORNECEDOR',
    'Editar fornecedores'
),

(
    'REALIZAR_COMPRA',
    'Registrar compras'
),

(
    'REALIZAR_VENDA',
    'Registrar vendas'
),

(
    'CONSULTAR_ESTOQUE',
    'Consultar estoque'
),

(
    'ALTERAR_ESTOQUE',
    'Realizar ajustes de estoque'
),

(
    'GERAR_RELATORIO',
    'Gerar relatórios'
),

(
    'GERENCIAR_USUARIOS',
    'Gerenciar usuários'
),

(
    'GERENCIAR_PERMISSOES',
    'Gerenciar permissões'
);


-- ============================================================
-- 19.9. DADOS INICIAIS - USUARIOS (senhas com bcrypt)
-- ============================================================

INSERT INTO usuario (
    login,
    senha
)

VALUES
(
    'admin',

    crypt(
        'admin123',
        gen_salt('bf', 12)
    )
),

(
    'vendedor',

    crypt(
        'vendedor123',
        gen_salt('bf', 12)
    )
);


-- ============================================================
-- 19.10. TODAS AS PERMISSOES PARA O ADMINISTRADOR
-- ============================================================

INSERT INTO usuario_permissao (
    usuario_id,
    permissao_id
)

SELECT
    u.id,
    pe.id

FROM usuario u

CROSS JOIN permissao pe

WHERE u.login = 'admin';


-- ============================================================
-- 19.11. PERMISSOES DO VENDEDOR
-- ============================================================

INSERT INTO usuario_permissao (
    usuario_id,
    permissao_id
)

SELECT
    u.id,
    pe.id

FROM usuario u

JOIN permissao pe
    ON pe.id IN (
        'CADASTRAR_CLIENTE',
        'EDITAR_CLIENTE',
        'REALIZAR_VENDA',
        'CONSULTAR_ESTOQUE'
    )

WHERE u.login = 'vendedor';


-- ============================================================
-- 20. VIEWS
-- ============================================================

-- ------------------------------------------------------------
-- 20.1 VIEW DE COMPRAS
-- ------------------------------------------------------------

CREATE OR REPLACE VIEW vw_compras AS

SELECT
    c.id_compra,
    c.data_compra,
    c.status,

    f.razao_social AS fornecedor,
    f.cnpj,

    COALESCE(
        SUM(
            (ic.quantidade * ic.valor_unitario)
            - ic.desconto
        ),
        0
    ) AS total_compra

FROM compra c

JOIN fornecedor f
    ON f.id_fornecedor = c.id_fornecedor

LEFT JOIN item_compra ic
    ON ic.id_compra = c.id_compra

GROUP BY
    c.id_compra,
    c.data_compra,
    c.status,
    f.razao_social,
    f.cnpj;


-- ------------------------------------------------------------
-- 20.2 VIEW DE VENDAS
-- ------------------------------------------------------------

CREATE OR REPLACE VIEW vw_vendas AS

SELECT
    v.id_venda,
    v.data_venda,
    v.status,

    COALESCE(
        c.nome,
        'CONSUMIDOR NÃO IDENTIFICADO'
    ) AS cliente,

    COALESCE(
        SUM(
            (iv.quantidade * iv.valor_unitario)
            - iv.desconto
        ),
        0
    ) - v.desconto AS total_venda

FROM venda v

LEFT JOIN cliente c
    ON c.id = v.id_cliente

LEFT JOIN item_venda iv
    ON iv.id_venda = v.id_venda

GROUP BY
    v.id_venda,
    v.data_venda,
    v.status,
    c.nome,
    v.desconto;


-- ------------------------------------------------------------
-- 20.3 VIEW DE ESTOQUE
-- ------------------------------------------------------------
CREATE OR REPLACE VIEW vw_estoque AS
SELECT
    p.id_produto,
    p.codigo,
    p.nome                     AS produto,
    c.nome                     AS categoria,
    um.sigla                   AS unidade,
    p.estoque_minimo,
    p.ativo,
    COALESCE(e.qtd, 0)::NUMERIC(12,3) AS qtd_entrada,
    COALESCE(s.qtd, 0)::NUMERIC(12,3) AS qtd_saida,
    (COALESCE(e.qtd, 0) - COALESCE(s.qtd, 0))::NUMERIC(12,3) AS qtd_estoque,
    (COALESCE(e.qtd, 0) - COALESCE(s.qtd, 0)) <= p.estoque_minimo AS abaixo_minimo
FROM produto p
JOIN categoria c       ON c.id_categoria = p.id_categoria
JOIN unidade_medida um ON um.id_unidade = p.id_unidade
LEFT JOIN (
    SELECT ic.id_produto, SUM(ic.quantidade) AS qtd
    FROM item_compra ic
    JOIN compra co ON co.id_compra = ic.id_compra
    WHERE co.status = 'RECEBIDA'
    GROUP BY ic.id_produto
) e ON e.id_produto = p.id_produto
LEFT JOIN (
    SELECT iv.id_produto, SUM(iv.quantidade) AS qtd
    FROM item_venda iv
    JOIN venda v ON v.id_venda = iv.id_venda
    WHERE v.status IN ('ABERTA', 'FINALIZADA')
    GROUP BY iv.id_produto
) s ON s.id_produto = p.id_produto;


-- ------------------------------------------------------------
-- 20.4 VIEWS PARA RELATÓRIOS
-- ------------------------------------------------------------

CREATE OR REPLACE VIEW vw_venda_itens AS
SELECT
    v.id_venda,
    v.data_venda,
    v.status,
    p.codigo,
    p.nome                                   AS produto,
    um.sigla                                 AS unidade,
    iv.quantidade,
    iv.valor_unitario,
    iv.desconto,
    (iv.quantidade * iv.valor_unitario) - iv.desconto AS subtotal
FROM item_venda iv
JOIN venda v           ON v.id_venda = iv.id_venda
JOIN produto p         ON p.id_produto = iv.id_produto
JOIN unidade_medida um ON um.id_unidade = p.id_unidade;

CREATE OR REPLACE VIEW vw_pagamentos_por_venda AS
SELECT
    vv.id_venda,
    vv.data_venda,
    vv.status,
    vv.cliente,
    vv.total_venda,
    COALESCE(pg.total_pago, 0)                  AS total_pago,
    vv.total_venda - COALESCE(pg.total_pago, 0) AS saldo_aberto
FROM vw_vendas vv
LEFT JOIN (
    SELECT id_venda, SUM(valor) AS total_pago
    FROM pagamento
    GROUP BY id_venda
) pg ON pg.id_venda = vv.id_venda;

CREATE OR REPLACE VIEW vw_clientes_completo AS
SELECT
    c.id,
    c.tipo_pessoa,
    c.nome,
    COALESCE(pf.cpf, pj.cnpj) AS documento,
    c.telefone,
    c.email,
    c.endereco,
    c.cidade,
    c.estado,
    c.ativo
FROM cliente c
LEFT JOIN pessoa_fisica   pf ON pf.cliente_id = c.id
LEFT JOIN pessoa_juridica pj ON pj.cliente_id = c.id;

CREATE OR REPLACE VIEW vw_vendas_por_vendedor AS
SELECT
    u.login                                  AS vendedor,
    date_trunc('month', v.data_venda)::DATE  AS mes,
    COUNT(*)                                 AS qtd_vendas,
    SUM(vv.total_venda)                      AS total_vendido,
    ROUND(AVG(vv.total_venda), 2)            AS ticket_medio
FROM venda v
JOIN usuario u     ON u.id = v.id_usuario
JOIN vw_vendas vv  ON vv.id_venda = v.id_venda
WHERE v.status = 'FINALIZADA'
GROUP BY u.login, date_trunc('month', v.data_venda);

CREATE OR REPLACE VIEW vw_produtos_mais_vendidos AS
SELECT
    p.id_produto,
    p.codigo,
    p.nome                     AS produto,
    c.nome                     AS categoria,
    um.sigla                   AS unidade,
    SUM(iv.quantidade)         AS qtd_vendida,
    SUM((iv.quantidade * iv.valor_unitario) - iv.desconto) AS receita
FROM item_venda iv
JOIN venda v           ON v.id_venda = iv.id_venda AND v.status = 'FINALIZADA'
JOIN produto p         ON p.id_produto = iv.id_produto
JOIN categoria c       ON c.id_categoria = p.id_categoria
JOIN unidade_medida um ON um.id_unidade = p.id_unidade
GROUP BY p.id_produto, p.codigo, p.nome, c.nome, um.sigla;

CREATE OR REPLACE VIEW vw_faturamento_forma_pagamento AS
SELECT
    pg.forma_pagamento,
    date_trunc('month', pg.data_pagamento)::DATE AS mes,
    COUNT(*)        AS qtd_pagamentos,
    SUM(pg.valor)   AS total_recebido
FROM pagamento pg
JOIN venda v ON v.id_venda = pg.id_venda AND v.status = 'FINALIZADA'
GROUP BY pg.forma_pagamento, date_trunc('month', pg.data_pagamento);

CREATE OR REPLACE VIEW vw_compras_por_fornecedor AS
SELECT
    fornecedor,
    cnpj,
    COUNT(*)           AS qtd_compras,
    SUM(total_compra)  AS total_comprado,
    MAX(data_compra)   AS ultima_compra
FROM vw_compras
WHERE status <> 'CANCELADA'
GROUP BY fornecedor, cnpj;


-- ============================================================
-- 21. GRUPOS, USUÁRIOS E PRIVILÉGIOS DO BANCO
-- ============================================================

-- ------------------------------------------------------------
-- 21.1 Grupos e usuarios com login
-- ------------------------------------------------------------

DO $$
DECLARE
    v_grupo TEXT;
BEGIN
    FOREACH v_grupo IN ARRAY ARRAY[
        'grp_admin', 'grp_gerente', 'grp_vendedor',
        'grp_estoque', 'grp_atendente', 'grp_backup'
    ]
    LOOP
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = v_grupo) THEN
            EXECUTE format('CREATE ROLE %I NOLOGIN', v_grupo);
        END IF;
    END LOOP;

    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_admin') THEN
        CREATE ROLE usr_admin     LOGIN PASSWORD 'pepinos' IN ROLE grp_admin;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_gerente') THEN
        CREATE ROLE usr_gerente   LOGIN PASSWORD 'pepinos' IN ROLE grp_gerente;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_vendedor') THEN
        CREATE ROLE usr_vendedor  LOGIN PASSWORD 'pepinos' IN ROLE grp_vendedor;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_estoque') THEN
        CREATE ROLE usr_estoque   LOGIN PASSWORD 'pepinos' IN ROLE grp_estoque;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_atendente') THEN
        CREATE ROLE usr_atendente LOGIN PASSWORD 'pepinos' IN ROLE grp_atendente;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'usr_backup') THEN
        CREATE ROLE usr_backup    LOGIN PASSWORD 'pepinos' IN ROLE grp_backup;
    END IF;
END;
$$;

-- backup le tudo (somente leitura), sem ser superusuario
GRANT pg_read_all_data TO grp_backup;

-- ------------------------------------------------------------
-- 21.2 CONEXÃO E SCHEMA
-- ------------------------------------------------------------
GRANT CONNECT ON DATABASE ebrick
    TO grp_admin, grp_gerente, grp_vendedor, grp_estoque, grp_atendente, grp_backup;

GRANT USAGE ON SCHEMA public
    TO grp_admin, grp_gerente, grp_vendedor, grp_estoque, grp_atendente, grp_backup;

-- ------------------------------------------------------------
-- 21.3 PRIVILÉGIOS EM TABELAS E VIEWS
-- ------------------------------------------------------------

-- 4.1 ADMIN: tudo
GRANT ALL ON ALL TABLES    IN SCHEMA public TO grp_admin;
GRANT ALL ON ALL SEQUENCES IN SCHEMA public TO grp_admin;

-- 4.2 GERENTE: lê tudo (menos credenciais); escreve no operacional; DELETE só em itens
GRANT SELECT ON ALL TABLES IN SCHEMA public TO grp_gerente;
REVOKE ALL ON usuario FROM grp_gerente;          -- senha nunca exposta
GRANT INSERT, UPDATE ON
    categoria, unidade_medida, produto, fornecedor,
    cliente, pessoa_fisica, pessoa_juridica,
    compra, item_compra, venda, item_venda, pagamento
TO grp_gerente;
GRANT DELETE ON item_compra, item_venda TO grp_gerente;

-- 4.3 VENDEDOR (sem acesso a compras, fornecedores e usuários)
GRANT SELECT ON
    categoria, unidade_medida, produto,
    cliente, pessoa_fisica, pessoa_juridica,
    venda, item_venda, pagamento,
    vw_vendas, vw_venda_itens, vw_estoque,
    vw_pagamentos_por_venda, vw_clientes_completo
TO grp_vendedor;
GRANT INSERT, UPDATE ON
    cliente, pessoa_fisica, pessoa_juridica,
    venda, item_venda, pagamento
TO grp_vendedor;
GRANT DELETE ON item_venda TO grp_vendedor;

-- 4.4 ESTOQUE (controle de estoque e compras)
GRANT SELECT ON
    categoria, unidade_medida, produto, fornecedor,
    compra, item_compra,
    vw_compras,
    vw_compras_por_fornecedor,
    vw_estoque
TO grp_estoque;
GRANT INSERT, UPDATE ON fornecedor, compra, item_compra TO grp_estoque;
GRANT DELETE ON item_compra TO grp_estoque;

-- 4.5 ATENDENTE (cadastro e consulta de clientes)
GRANT SELECT ON
    cliente, pessoa_fisica, pessoa_juridica, vw_clientes_completo,
    categoria, unidade_medida, produto
TO grp_atendente;
GRANT INSERT, UPDATE ON cliente, pessoa_fisica, pessoa_juridica TO grp_atendente;


-- ------------------------------------------------------------
-- 21.4 PROCEDURES: só os grupos autorizados executam
-- ------------------------------------------------------------
REVOKE EXECUTE ON PROCEDURE sp_finalizar_venda(BIGINT)  FROM PUBLIC;
REVOKE EXECUTE ON PROCEDURE sp_cancelar_venda(BIGINT)   FROM PUBLIC;
REVOKE EXECUTE ON PROCEDURE sp_receber_compra(BIGINT)   FROM PUBLIC;
REVOKE EXECUTE ON PROCEDURE sp_cadastrar_cliente(VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, CHAR, BIGINT) FROM PUBLIC;

GRANT EXECUTE ON PROCEDURE sp_finalizar_venda(BIGINT)  TO grp_admin, grp_gerente, grp_vendedor;
GRANT EXECUTE ON PROCEDURE sp_cancelar_venda(BIGINT)   TO grp_admin, grp_gerente;
GRANT EXECUTE ON PROCEDURE sp_receber_compra(BIGINT)   TO grp_admin, grp_gerente, grp_estoque;
GRANT EXECUTE ON PROCEDURE sp_cadastrar_cliente(VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, VARCHAR, CHAR, BIGINT)
    TO grp_admin, grp_gerente, grp_vendedor, grp_atendente;


-- ============================================================
-- FIM
-- ============================================================
