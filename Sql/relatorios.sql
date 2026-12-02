-- ============================================================
-- EBRICK - SELECTS DOS RELATÓRIOS
-- ============================================================
-- Rode depois do ebrick.sql. Cada consulta é independente:
-- selecione uma e execute. Onde houver parâmetro (ex.: id_venda),
-- troque o valor de exemplo.
-- ============================================================

-- ------------------------------------------------------------
-- R01. Vendas por período (view vw_vendas)
-- ------------------------------------------------------------
SELECT id_venda, data_venda, status, cliente, total_venda
FROM vw_vendas
WHERE data_venda >= CURRENT_DATE - INTERVAL '30 days'
  AND status = 'FINALIZADA'
ORDER BY data_venda DESC;

-- ------------------------------------------------------------
-- R02. Itens de uma venda (nota/comprovante)  -> parâmetro: id_venda
-- ------------------------------------------------------------
SELECT id_venda, codigo, produto, unidade, quantidade,
       valor_unitario, desconto, subtotal
FROM vw_venda_itens
WHERE id_venda = 1
ORDER BY produto;

-- ------------------------------------------------------------
-- R03. Desempenho por vendedor e mês
-- ------------------------------------------------------------
SELECT vendedor, mes, qtd_vendas, total_vendido, ticket_medio
FROM vw_vendas_por_vendedor
ORDER BY mes DESC, total_vendido DESC;

-- ------------------------------------------------------------
-- R04. Top 10 produtos mais vendidos
-- ------------------------------------------------------------
SELECT codigo, produto, categoria, unidade, qtd_vendida, receita
FROM vw_produtos_mais_vendidos
ORDER BY qtd_vendida DESC
LIMIT 10;

-- ------------------------------------------------------------
-- R05. Faturamento por forma de pagamento
-- ------------------------------------------------------------
SELECT forma_pagamento, mes, qtd_pagamentos, total_recebido
FROM vw_faturamento_forma_pagamento
ORDER BY mes DESC, total_recebido DESC;

-- ------------------------------------------------------------
-- R06. Produtos com estoque igual ou abaixo do mínimo (RF14)
-- ------------------------------------------------------------
SELECT codigo, produto, categoria, unidade,
       qtd_estoque, estoque_minimo,
       estoque_minimo - qtd_estoque AS falta_para_minimo
FROM vw_estoque
WHERE ativo
  AND abaixo_minimo
ORDER BY falta_para_minimo DESC, produto;

-- ------------------------------------------------------------
-- R07. Posição do estoque (RF13)
-- ------------------------------------------------------------
SELECT codigo, produto, categoria, unidade,
       qtd_entrada, qtd_saida, qtd_estoque, estoque_minimo
FROM vw_estoque
WHERE ativo
ORDER BY categoria, produto;

-- ------------------------------------------------------------
-- R08. Compras por fornecedor
-- ------------------------------------------------------------
SELECT fornecedor, cnpj, qtd_compras, total_comprado, ultima_compra
FROM vw_compras_por_fornecedor
ORDER BY total_comprado DESC;

-- ------------------------------------------------------------
-- R10. Vendas com saldo em aberto (contas a receber)
-- ------------------------------------------------------------
SELECT id_venda, data_venda, cliente, total_venda, total_pago, saldo_aberto
FROM vw_pagamentos_por_venda
WHERE status <> 'CANCELADA'
  AND saldo_aberto > 0
ORDER BY data_venda;

-- ------------------------------------------------------------
-- R11. Ficha de clientes com CPF/CNPJ
-- ------------------------------------------------------------
SELECT id, tipo_pessoa, nome, documento, telefone, email, cidade, estado
FROM vw_clientes_completo
WHERE ativo
ORDER BY nome;

-- ------------------------------------------------------------
-- R12. Ranking de clientes por valor comprado (JOIN cliente x vendas)
-- ------------------------------------------------------------
SELECT cc.nome, cc.documento,
       COUNT(vv.id_venda)  AS qtd_compras,
       SUM(vv.total_venda) AS total_gasto
FROM vw_clientes_completo cc
JOIN venda v      ON v.id_cliente = cc.id
JOIN vw_vendas vv ON vv.id_venda = v.id_venda
WHERE v.status = 'FINALIZADA'
GROUP BY cc.nome, cc.documento
ORDER BY total_gasto DESC;

-- ------------------------------------------------------------
-- R13. Produtos sem venda nos últimos 90 dias
-- ------------------------------------------------------------
SELECT p.codigo, p.nome, c.nome AS categoria
FROM produto p
JOIN categoria c   ON c.id_categoria = p.id_categoria
WHERE p.ativo
  AND NOT EXISTS (
        SELECT 1
        FROM item_venda iv
        JOIN venda v ON v.id_venda = iv.id_venda
        WHERE iv.id_produto = p.id_produto
          AND v.status = 'FINALIZADA'
          AND v.data_venda >= CURRENT_DATE - INTERVAL '90 days'
  )
ORDER BY p.nome;
