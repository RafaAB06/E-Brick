# Dicionário de Dados — EBrick

Sistema de gerenciamento de loja de materiais de construção.

| Item | Descrição |
|---|---|
| SGBD | PostgreSQL 18 (o script também roda no 16 ou superior) |
| Banco de dados | `ebrick` |
| Extensão | `pgcrypto` (criptografia das senhas) |
| Total de tabelas | 15 |
| Script | [`Sql/ebrick.sql`](../Sql/ebrick.sql) (relatórios em [`Sql/relatorios.sql`](../Sql/relatorios.sql)) |
| Diagrama | [Diagrama ER](Diagrama%20ER/Diagrama_Ebrick.pdf) |

**Legenda das colunas**

| Termo | Significado |
|---|---|
| PK | Chave primária |
| FK | Chave estrangeira |
| UQ | Valor único (não pode se repetir) |
| Obrigatório | `Sim` = não aceita valor vazio (`NOT NULL`); `Não` = aceita valor vazio |
| Identity | Valor gerado automaticamente pelo banco |

---

## Sumário

| Grupo | Tabelas |
|---|---|
| Produtos | [categoria](#categoria), [unidade_medida](#unidade_medida), [produto](#produto) |
| Compras | [fornecedor](#fornecedor), [compra](#compra), [item_compra](#item_compra) |
| Clientes e vendas | [cliente](#cliente), [pessoa_fisica](#pessoa_fisica), [pessoa_juridica](#pessoa_juridica), [venda](#venda), [item_venda](#item_venda), [pagamento](#pagamento) |
| Acesso ao sistema | [usuario](#usuario), [permissao](#permissao), [usuario_permissao](#usuario_permissao) |

---

## Produtos

### categoria

Categorias dos produtos (ex.: Cimentos, Tintas, Ferramentas).

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_categoria | BIGINT | PK | Sim | Identity | Identificador da categoria |
| nome | VARCHAR(100) | UQ | Sim | | Nome da categoria |
| descricao | VARCHAR(255) | | Não | | Descrição da categoria |

### unidade_medida

Unidades de medida usadas nos produtos (ex.: UN, KG, M, M2, M3, SC).

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_unidade | BIGINT | PK | Sim | Identity | Identificador da unidade |
| sigla | VARCHAR(10) | UQ | Sim | | Sigla da unidade (ex.: `SC`) |
| descricao | VARCHAR(50) | | Sim | | Nome por extenso (ex.: Saco) |

### produto

Produtos vendidos pela loja.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_produto | BIGINT | PK | Sim | Identity | Identificador do produto |
| codigo | VARCHAR(30) | UQ | Sim | | Código interno do produto |
| nome | VARCHAR(150) | | Sim | | Nome do produto |
| descricao | TEXT | | Não | | Descrição detalhada |
| id_categoria | BIGINT | FK → categoria(id_categoria) | Sim | | Categoria do produto |
| id_unidade | BIGINT | FK → unidade_medida(id_unidade) | Sim | | Unidade de medida do produto |
| preco_venda | NUMERIC(12,2) | | Sim | | Preço de venda. Regra: `>= 0` |
| estoque_minimo | NUMERIC(12,3) | | Sim | `0` | Quantidade mínima desejada. Regra: `>= 0` |
| ativo | BOOLEAN | | Sim | `TRUE` | Indica se o produto está ativo |

> A quantidade em estoque não é uma coluna: é calculada pela view [`vw_estoque`](#views) a partir das compras recebidas e das vendas.

---

## Compras

### fornecedor

Empresas que fornecem mercadoria para a loja.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_fornecedor | BIGINT | PK | Sim | Identity | Identificador do fornecedor |
| razao_social | VARCHAR(150) | | Sim | | Razão social |
| nome_fantasia | VARCHAR(150) | | Não | | Nome fantasia |
| cnpj | VARCHAR(18) | UQ | Não | | CNPJ do fornecedor |
| telefone | VARCHAR(20) | | Não | | Telefone de contato |
| email | VARCHAR(150) | | Não | | E-mail de contato |
| endereco | VARCHAR(200) | | Não | | Endereço |
| cidade | VARCHAR(100) | | Não | | Cidade |
| estado | CHAR(2) | | Não | | Sigla do estado (ex.: `SC`) |
| ativo | BOOLEAN | | Sim | `TRUE` | Indica se o fornecedor está ativo |

### compra

Cabeçalho de cada compra feita a um fornecedor.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_compra | BIGINT | PK | Sim | Identity | Identificador da compra |
| id_fornecedor | BIGINT | FK → fornecedor(id_fornecedor) | Sim | | Fornecedor da compra |
| id_usuario | BIGINT | FK → usuario(id) | Sim | | Usuário que registrou a compra |
| data_compra | TIMESTAMP | | Sim | `CURRENT_TIMESTAMP` | Data e hora da compra |
| status | VARCHAR(20) | | Sim | `'ABERTA'` | Situação da compra. Valores: `ABERTA`, `RECEBIDA`, `CANCELADA` |
| observacao | TEXT | | Não | | Observações |

### item_compra

Produtos de cada compra.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_item_compra | BIGINT | PK | Sim | Identity | Identificador do item |
| id_compra | BIGINT | FK → compra(id_compra) | Sim | | Compra à qual o item pertence |
| id_produto | BIGINT | FK → produto(id_produto) | Sim | | Produto comprado |
| quantidade | NUMERIC(12,3) | | Sim | | Quantidade comprada. Regra: `> 0` |
| valor_unitario | NUMERIC(12,2) | | Sim | | Valor unitário pago. Regra: `>= 0` |
| desconto | NUMERIC(12,2) | | Sim | `0` | Desconto do item. Regra: `>= 0` |

Regras da tabela:

| Regra | Descrição |
|---|---|
| `UNIQUE (id_compra, id_produto)` | O mesmo produto não pode aparecer duas vezes na mesma compra |
| `CHECK (desconto <= quantidade * valor_unitario)` | O desconto não pode ser maior que o valor do item |

---

## Clientes e vendas

### cliente

Dados comuns de todos os clientes. O documento (CPF ou CNPJ) fica nas tabelas `pessoa_fisica` e `pessoa_juridica`.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id | BIGINT | PK | Sim | Identity | Identificador do cliente |
| tipo_pessoa | VARCHAR(2) | | Sim | | Tipo de pessoa. Valores: `PF`, `PJ` |
| nome | VARCHAR(150) | | Sim | | Nome ou razão social |
| telefone | VARCHAR(20) | | Não | | Telefone de contato |
| email | VARCHAR(150) | | Não | | E-mail de contato |
| endereco | VARCHAR(200) | | Não | | Endereço |
| cidade | VARCHAR(100) | | Não | | Cidade |
| estado | CHAR(2) | | Não | | Sigla do estado |
| ativo | BOOLEAN | | Sim | `TRUE` | Indica se o cliente está ativo |

### pessoa_fisica

Dados específicos do cliente pessoa física. Relação 1:1 com `cliente`.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| cpf | CHAR(11) | PK | Sim | | CPF, somente números. Regra: 11 dígitos |
| cliente_id | BIGINT | FK → cliente(id), UQ | Sim | | Cliente ao qual o CPF pertence |

### pessoa_juridica

Dados específicos do cliente pessoa jurídica. Relação 1:1 com `cliente`.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| cnpj | CHAR(14) | PK | Sim | | CNPJ, somente números. Regra: 14 dígitos |
| cliente_id | BIGINT | FK → cliente(id), UQ | Sim | | Cliente ao qual o CNPJ pertence |

### venda

Cabeçalho de cada venda.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_venda | BIGINT | PK | Sim | Identity | Identificador da venda |
| id_cliente | BIGINT | FK → cliente(id) | Não | | Cliente da venda. Vazio quando o consumidor não é identificado |
| id_usuario | BIGINT | FK → usuario(id) | Sim | | Usuário que registrou a venda |
| data_venda | TIMESTAMP | | Sim | `CURRENT_TIMESTAMP` | Data e hora da venda |
| status | VARCHAR(20) | | Sim | `'ABERTA'` | Situação da venda. Valores: `ABERTA`, `FINALIZADA`, `CANCELADA` |
| desconto | NUMERIC(12,2) | | Sim | `0` | Desconto geral da venda. Regra: `>= 0` |

### item_venda

Produtos de cada venda.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_item_venda | BIGINT | PK | Sim | Identity | Identificador do item |
| id_venda | BIGINT | FK → venda(id_venda) | Sim | | Venda à qual o item pertence |
| id_produto | BIGINT | FK → produto(id_produto) | Sim | | Produto vendido |
| quantidade | NUMERIC(12,3) | | Sim | | Quantidade vendida. Regra: `> 0` |
| valor_unitario | NUMERIC(12,2) | | Sim | | Valor unitário cobrado. Regra: `>= 0` |
| desconto | NUMERIC(12,2) | | Sim | `0` | Desconto do item. Regra: `>= 0` |

Regras da tabela:

| Regra | Descrição |
|---|---|
| `UNIQUE (id_venda, id_produto)` | O mesmo produto não pode aparecer duas vezes na mesma venda |
| `CHECK (desconto <= quantidade * valor_unitario)` | O desconto não pode ser maior que o valor do item |

### pagamento

Pagamentos recebidos em cada venda. Uma venda pode ter mais de um pagamento.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id_pagamento | BIGINT | PK | Sim | Identity | Identificador do pagamento |
| id_venda | BIGINT | FK → venda(id_venda) | Sim | | Venda paga |
| forma_pagamento | VARCHAR(30) | | Sim | | Forma de pagamento. Valores: `DINHEIRO`, `PIX`, `CARTAO_CREDITO`, `CARTAO_DEBITO`, `BOLETO` |
| valor | NUMERIC(12,2) | | Sim | | Valor pago. Regra: `> 0` |
| data_pagamento | TIMESTAMP | | Sim | `CURRENT_TIMESTAMP` | Data e hora do pagamento |

---

## Acesso ao sistema

### usuario

Usuários que acessam o sistema.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id | BIGSERIAL | PK | Sim | Auto incremento | Identificador do usuário |
| login | VARCHAR(64) | UQ | Sim | | Nome de login |
| senha | VARCHAR(255) | | Sim | | Senha criptografada (bcrypt, via `pgcrypto`) |

### permissao

Permissões que podem ser dadas aos usuários (ex.: `REALIZAR_VENDA`).

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| id | VARCHAR(64) | PK | Sim | | Código da permissão (ex.: `REALIZAR_VENDA`) |
| nome | VARCHAR(128) | UQ | Sim | | Nome da permissão (ex.: Registrar vendas) |

### usuario_permissao

Tabela de ligação entre usuários e permissões (relação de muitos para muitos). A chave primária é composta.

| Coluna | Tipo | Chave | Obrigatório | Padrão | Descrição |
|---|---|---|---|---|---|
| usuario_id | BIGINT | PK, FK → usuario(id) | Sim | | Usuário que recebe a permissão |
| permissao_id | VARCHAR(64) | PK, FK → permissao(id) | Sim | | Permissão concedida |

---

## Relacionamentos

Lê-se: um registro da tabela "pai" pode ter nenhum ou vários registros na tabela "filha".

| Tabela pai | Tabela filha | Coluna de ligação | Cardinalidade |
|---|---|---|---|
| categoria | produto | id_categoria | 1 : 0..N |
| unidade_medida | produto | id_unidade | 1 : 0..N |
| fornecedor | compra | id_fornecedor | 1 : 0..N |
| usuario | compra | id_usuario | 1 : 0..N |
| compra | item_compra | id_compra | 1 : 0..N |
| produto | item_compra | id_produto | 1 : 0..N |
| cliente | venda | id_cliente | 0..1 : 0..N |
| usuario | venda | id_usuario | 1 : 0..N |
| venda | item_venda | id_venda | 1 : 0..N |
| produto | item_venda | id_produto | 1 : 0..N |
| venda | pagamento | id_venda | 1 : 0..N |
| cliente | pessoa_fisica | cliente_id | 1 : 0..1 |
| cliente | pessoa_juridica | cliente_id | 1 : 0..1 |
| usuario | usuario_permissao | usuario_id | 1 : 0..N |
| permissao | usuario_permissao | permissao_id | 1 : 0..N |

---

## Índices

O PostgreSQL cria índice sozinho apenas para `PRIMARY KEY` e `UNIQUE`. Chaves estrangeiras não ganham índice automático, por isso estão listadas aqui. As FKs que já são a primeira coluna de uma PK ou de um `UNIQUE` (`item_compra.id_compra`, `item_venda.id_venda`, `pessoa_fisica.cliente_id`, `pessoa_juridica.cliente_id`, `usuario_permissao.usuario_id`) já estão cobertas.

| Índice | Tabela | Coluna(s) | Finalidade |
|---|---|---|---|
| idx_produto_nome | produto | nome | Busca e ordenação de produtos pelo nome |
| idx_cliente_nome | cliente | nome | Busca e ordenação de clientes pelo nome |
| idx_fornecedor_razao | fornecedor | razao_social | Busca e ordenação de fornecedores pela razão social |
| idx_compra_data | compra | data_compra | Consultas de compras por período |
| idx_venda_data | venda | data_venda | Consultas de vendas por período |
| idx_produto_categoria | produto | id_categoria | FK: produtos de uma categoria |
| idx_produto_unidade | produto | id_unidade | FK: produtos de uma unidade de medida |
| idx_compra_fornecedor | compra | id_fornecedor | FK: histórico de compras do fornecedor |
| idx_compra_usuario | compra | id_usuario | FK: compras registradas por um usuário |
| idx_item_compra_produto | item_compra | id_produto | FK: cálculo do estoque e histórico de compras do produto |
| idx_venda_cliente | venda | id_cliente | FK: histórico e ranking de vendas do cliente |
| idx_venda_usuario | venda | id_usuario | FK: vendas por vendedor |
| idx_item_venda_produto | item_venda | id_produto | FK: cálculo do estoque e produtos mais vendidos |
| idx_pagamento_venda | pagamento | id_venda | FK: pagamentos e saldo de uma venda |
| idx_usuario_permissao_permissao | usuario_permissao | permissao_id | FK: usuários que têm uma permissão |
| idx_compra_status_data | compra | status, data_compra | Compras aguardando recebimento e relatórios por situação e período |
| idx_venda_status_data | venda | status, data_venda | Vendas em aberto e relatório de vendas finalizadas por período (R01) |
| uq_usuario_login_lower | usuario | LOWER(login) | Login sem diferenciar maiúsculas (`fn_autenticar_usuario`) e impede "Admin" e "admin" como usuários diferentes |

---

## Views

| View | Finalidade |
|---|---|
| vw_compras | Compras com o nome do fornecedor e o total de cada compra |
| vw_vendas | Vendas com o nome do cliente e o total de cada venda |
| vw_venda_itens | Itens de cada venda com produto, unidade e subtotal |
| vw_pagamentos_por_venda | Total da venda, total pago e saldo em aberto |
| vw_clientes_completo | Clientes com o documento (CPF ou CNPJ) |
| vw_vendas_por_vendedor | Quantidade, total vendido e ticket médio por vendedor e mês |
| vw_produtos_mais_vendidos | Quantidade vendida e receita por produto |
| vw_faturamento_forma_pagamento | Total recebido por forma de pagamento e mês |
| vw_compras_por_fornecedor | Quantidade e total comprado por fornecedor |
| vw_estoque | Estoque de cada produto: entradas (compras `RECEBIDA`), saídas (vendas `ABERTA` e `FINALIZADA`), saldo e se está no mínimo ou abaixo |

---

## Funções e procedures

| Nome | Tipo | Finalidade |
|---|---|---|
| fn_autenticar_usuario | Função | Faz o login: confere o login e a senha e devolve o usuário com as suas permissões |
| fn_usuario_tem_permissao | Função | Informa se um usuário possui determinada permissão |
| sp_finalizar_venda | Procedure | Finaliza a venda, após conferir se há itens, se o desconto é válido e se os pagamentos cobrem o total |
| sp_cancelar_venda | Procedure | Cancela uma venda |
| sp_receber_compra | Procedure | Marca a compra como recebida, após conferir se ela está aberta e tem itens |
| sp_cadastrar_cliente | Procedure | Cadastra o cliente e o documento (CPF ou CNPJ) em uma única operação |

---

## Grupos de acesso no banco

| Grupo | Acesso |
|---|---|
| grp_admin | Acesso total |
| grp_gerente | Leitura de tudo, exceto a tabela `usuario`. Escrita no cadastro, compras e vendas |
| grp_vendedor | Clientes, vendas, itens, pagamentos e consulta do estoque (`vw_estoque`). Sem acesso a compras, fornecedores e usuários |
| grp_estoque | Produtos, fornecedores, compras, itens de compra e `vw_estoque` |
| grp_atendente | Cadastro e consulta de clientes, e consulta de produtos |
| grp_backup | Somente leitura de todo o banco |

Os grupos e usuários do banco (`grp_*`, `usr_*`) pertencem ao servidor PostgreSQL, não ao banco `ebrick`. O script só os cria se ainda não existirem, então pode ser executado de novo depois de recriar o banco.

---

## Regras de negócio aplicadas pelo sistema

| Regra | Onde |
|---|---|
| Compra começa `ABERTA` e pode ser editada; ao confirmar o recebimento vira `RECEBIDA` e os itens entram no estoque | `sp_receber_compra`, aba Compras |
| Compra `RECEBIDA` só pode ser cancelada se o estoque ainda tiver as quantidades que ela trouxe | aba Compras |
| Venda `ABERTA` já reserva os produtos no estoque; não é possível vender mais do que o estoque disponível | `vw_estoque`, aba Vendas |
| Venda aceita vários pagamentos; é finalizada quando os pagamentos cobrem o total | `sp_finalizar_venda`, aba Vendas |
| Cancelar uma venda devolve os produtos ao estoque | `sp_cancelar_venda`, `vw_estoque` |
| O valor unitário da venda é o preço do produto no momento da venda | `item_venda.valor_unitario` |
| Senhas gravadas com bcrypt (custo 12) | `pgcrypto`, `fn_autenticar_usuario` |
