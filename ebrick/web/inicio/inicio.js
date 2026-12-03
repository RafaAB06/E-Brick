import * as lib from "/lib.js";

const sessao = await lib.montarLayout("inicio");

const painel = document.getElementById("painel");
const resumo = document.getElementById("resumo");

const hora = new Date().getHours();
document.getElementById("saudacao").textContent =
    `${hora < 12 ? "Bom dia" : hora < 18 ? "Boa tarde" : "Boa noite"}, ${sessao.login}.`;

// Números calculados no banco (só vêm os blocos que o usuário pode ver).
const result = await lib.post("/inicio/resumo");
const dados = await lib.lerJson(result, {});
if (!result.ok) lib.aviso(result.message, "erro");

const { reposicao, vendas, compras } = dados;

function plural(n, um, varios) {
    return `${n} ${n === 1 ? um : varios}`;
}

/* ---- Frase de resumo -------------------------------------------------- */

const partes = [];
if (reposicao?.total) partes.push(plural(reposicao.total, "produto precisa de reposição", "produtos precisam de reposição"));
if (vendas?.abertas) partes.push(plural(vendas.abertas, "venda espera pagamento", "vendas esperam pagamento"));
if (compras?.abertas) partes.push(plural(compras.abertas, "compra aguarda recebimento", "compras aguardam recebimento"));

if (!reposicao && !vendas && !compras) {
    resumo.textContent = "Escolha um módulo para começar.";
} else if (partes.length) {
    resumo.textContent = partes.length === 1
        ? `${partes[0]}.`
        : `${partes.slice(0, -1).join(", ")} e ${partes.at(-1)}.`;
} else {
    resumo.textContent = "Tudo em dia: nada para repor, receber ou conferir.";
}

/* ---- Blocos ----------------------------------------------------------- */

const esquerda = document.createElement("div");
const direita = document.createElement("div");
esquerda.className = direita.className = "painel-coluna";

if (reposicao) {
    esquerda.insertAdjacentHTML("beforeend", `
        <section class="bloco" aria-labelledby="t-repor">
            <div class="bloco-topo">
                <h2 id="t-repor">Reposição</h2>
                <a href="/estoque/index.html#repor">${reposicao.total > reposicao.itens.length ? `Ver todos (${reposicao.total})` : "Abrir estoque"}</a>
            </div>
            <div class="tabela-moldura">
                ${reposicao.itens.length ? `
                <table>
                    <thead><tr><th>Produto</th><th>Em estoque</th><th class="dir">Para o mínimo</th></tr></thead>
                    <tbody>${reposicao.itens.map(linhaReposicao).join("")}</tbody>
                </table>` : `
                <div class="estado"><strong>Nada para repor</strong><p>Todos os produtos ativos estão acima do estoque mínimo.</p></div>`}
            </div>
        </section>`);
}

function linhaReposicao(p) {
    const falta = Math.max(Number(p.estoque_minimo) - Number(p.qtd_estoque), 0);
    const texto = falta > 0 ? `${lib.quantidade(falta)} ${lib.esc(p.unidade.sigla)}` : "No limite";
    return `
        <tr>
            <td><span class="principal">${lib.esc(p.nome)}</span><span class="secundario codigo">${lib.esc(p.codigo)}</span></td>
            <td>${lib.medidorEstoque(p)}</td>
            <td class="dir"><span class="falta">${texto}</span></td>
        </tr>`;
}

if (vendas) {
    direita.insertAdjacentHTML("beforeend", `
        <section class="bloco" aria-labelledby="t-vendas">
            <div class="bloco-topo">
                <h2 id="t-vendas">Vendas</h2>
                <a href="/vendas/index.html${vendas.abertas ? "#abertas" : ""}">Abrir vendas</a>
            </div>
            <div class="totais">
                <div><span>Recebido este mês</span><strong>${lib.dinheiro(vendas.recebido_mes)}</strong></div>
                <div><span>A receber</span><strong>${lib.dinheiro(vendas.a_receber)}</strong></div>
            </div>
            <div class="tabela-moldura">
                ${vendas.lista.length ? `
                <table>
                    <thead><tr><th>Esperando pagamento</th><th class="dir">Falta</th></tr></thead>
                    <tbody>${vendas.lista.map((v) => `
                        <tr>
                            <td><span class="principal">${lib.esc(v.cliente?.nome ?? "Consumidor não identificado")}</span>
                                <span class="secundario">nº ${v.id} · ${lib.formatarData(v.data_venda)}</span></td>
                            <td class="dir num">${lib.dinheiro(v.saldo)}</td>
                        </tr>`).join("")}
                    </tbody>
                </table>` : `
                <div class="estado"><strong>Nenhuma venda em aberto</strong><p>As vendas registradas aparecem aqui até serem pagas.</p></div>`}
            </div>
        </section>`);
}

if (compras) {
    direita.insertAdjacentHTML("beforeend", `
        <section class="bloco" aria-labelledby="t-compras">
            <div class="bloco-topo">
                <h2 id="t-compras">Compras</h2>
                <a href="/compras/index.html${compras.abertas ? "#aguardando" : ""}">Abrir compras</a>
            </div>
            <div class="totais">
                <div><span>Aguardando recebimento</span><strong>${compras.abertas}</strong></div>
                <div><span>Valor em pedidos</span><strong>${lib.dinheiro(compras.valor)}</strong></div>
            </div>
            <div class="tabela-moldura">
                ${compras.lista.length ? `
                <table>
                    <thead><tr><th>Aguardando mercadoria</th><th class="dir">Total</th></tr></thead>
                    <tbody>${compras.lista.map((c) => `
                        <tr>
                            <td><span class="principal">${lib.esc(c.fornecedor.razao_social)}</span>
                                <span class="secundario">nº ${c.id} · ${lib.formatarData(c.data_compra)}</span></td>
                            <td class="dir num">${lib.dinheiro(c.total)}</td>
                        </tr>`).join("")}
                    </tbody>
                </table>` : `
                <div class="estado"><strong>Nenhuma compra aguardando</strong><p>Os pedidos aos fornecedores aparecem aqui até a mercadoria chegar.</p></div>`}
            </div>
        </section>`);
}

if (esquerda.children.length) painel.append(esquerda);
if (direita.children.length) painel.append(direita);
painel.classList.toggle("uma-coluna", painel.children.length === 1);

if (!reposicao && !vendas && !compras) {
    const atalhos = sessao.abas.filter((a) => ["clientes", "fornecedores", "usuarios"].includes(a.id));
    painel.insertAdjacentHTML("beforeend", atalhos.length
        ? `<div class="modulos">${atalhos.map((a) =>
            `<a class="botao" href="/${a.id}/index.html">${lib.icones[a.id] ?? ""}${lib.esc(a.nome)}</a>`).join("")}</div>`
        : `<div class="estado"><strong>Nenhum módulo liberado</strong><p>Peça ao administrador para liberar o acesso aos módulos de que você precisa.</p></div>`);
}
