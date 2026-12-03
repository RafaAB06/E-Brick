import * as lib from "/lib.js";

/* ==========================================================================
   Gaveta "Nova venda": cliente (ou consumidor não identificado), produtos
   com conferência de estoque e desconto geral.
   ========================================================================== */

const CONSUMIDOR = { id: null, nome: "Consumidor não identificado" };

export function iniciarNovaVenda({ aoRegistrar }) {
    const $ = (id) => document.getElementById(id);
    const dialog = $("gaveta-nova");
    const gaveta = new lib.Gaveta(dialog);
    const escolhido = $("cliente-escolhido");
    const escolher = $("escolher-cliente");
    const inputCliente = document.querySelector("#seletor-cliente input");
    const inputProduto = document.querySelector("#seletor-produto input");
    const tbody = $("itens");
    const vazio = $("itens-vazio");
    const tabela = tbody.closest("table");
    const desconto = $("desconto");
    const subtotalEl = $("subtotal");
    const total = $("total");

    let cliente; // undefined = ainda não escolhido; CONSUMIDOR = sem identificação
    /** id do produto -> { produto, qtd, tr } */
    const itens = new Map();

    /* ---- Cliente ---- */

    new lib.Seletor({
        raiz: $("seletor-cliente"),
        buscar: (termo) => lib.buscarEm("buscar_clientes", termo),
        renderizar: (c) => {
            const d = lib.documento(c);
            return `<span><span class="principal">${lib.esc(c.nome)}</span>
                        <span class="secundario">${lib.esc(c.cidade ?? "")}${c.estado ? ` / ${lib.esc(c.estado)}` : ""}</span></span>
                    <span class="lado codigo">${lib.esc(d.valor)}</span>`;
        },
        aoEscolher: (c) => definirCliente(c),
    });

    $("sem-cliente").addEventListener("click", () => definirCliente(CONSUMIDOR));

    function definirCliente(c) {
        cliente = c;
        if (c) gaveta.erro("");
        escolher.classList.toggle("oculto", Boolean(c));
        escolhido.classList.toggle("oculto", !c);
        $("sem-cliente").classList.toggle("oculto", Boolean(c));
        if (!c) {
            escolhido.innerHTML = "";
            return;
        }
        const d = lib.documento(c);
        escolhido.innerHTML = `
            <div><span class="principal">${lib.esc(c.nome)}</span>
                 <span class="secundario">${c === CONSUMIDOR ? "Venda sem cadastro de cliente" : `${lib.esc(d.tipo)} ${lib.esc(d.valor)}`}</span></div>
            <button type="button" class="botao botao-fantasma">Trocar</button>`;
        escolhido.querySelector("button").addEventListener("click", () => {
            definirCliente(undefined);
            inputCliente.focus();
        });
        inputProduto.focus();
    }

    /* ---- Produtos ---- */

    new lib.Seletor({
        raiz: $("seletor-produto"),
        buscar: (termo) => lib.buscarEm("buscar_produtos", termo),
        disponivel: (p) => Number(p.qtd_estoque) > 0,
        renderizar: (p) => {
            const estoque = Number(p.qtd_estoque);
            return `<span><span class="principal">${lib.esc(p.nome)}</span>
                        <span class="secundario codigo">${lib.esc(p.codigo)}</span></span>
                    <span class="lado">${lib.dinheiro(p.preco_venda)}<span class="secundario">${
                        estoque > 0 ? `${lib.quantidade(estoque)} ${lib.esc(p.unidade.sigla)} em estoque` : "Sem estoque"}</span></span>`;
        },
        aoEscolher: (p) => adicionarItem(p),
    });

    function adicionarItem(p) {
        gaveta.erro("");
        if (itens.has(p.id)) {
            const input = itens.get(p.id).tr.querySelector("input");
            input.focus();
            input.select();
            return;
        }

        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td><span class="principal">${lib.esc(p.nome)}</span><span class="secundario codigo">${lib.esc(p.codigo)}</span>
                <span class="limite oculto"></span></td>
            <td>
                <label class="qtd">
                    <span class="sr">Quantidade de ${lib.esc(p.nome)}</span>
                    <input inputmode="decimal" autocomplete="off" value="1">
                    <span class="mudo">${lib.esc(p.unidade.sigla)}</span>
                </label>
            </td>
            <td class="dir num opcional">${lib.dinheiro(p.preco_venda)}</td>
            <td class="dir num subtotal"></td>
            <td class="dir"><button type="button" class="botao botao-fantasma botao-icone" aria-label="Remover ${lib.esc(p.nome)}">${lib.icones.fechar}</button></td>`;

        const item = { produto: p, qtd: 1, tr };
        itens.set(p.id, item);
        tbody.append(tr);

        const input = tr.querySelector("input");
        input.addEventListener("input", () => {
            validarItem(item);
            atualizarTotal();
        });
        tr.querySelector("button").addEventListener("click", () => {
            itens.delete(p.id);
            tr.remove();
            atualizarTotal();
            inputProduto.focus();
        });

        validarItem(item);
        atualizarTotal();
        input.focus();
        input.select();
    }

    /** Devolve a mensagem de erro do item, ou "" se estiver válido. */
    function validarItem(item) {
        const input = item.tr.querySelector("input");
        item.qtd = lib.numero(input.value);
        const estoque = Number(item.produto.qtd_estoque);
        const unidade = item.produto.unidade;

        let erro = "";
        if (!Number.isFinite(item.qtd) || item.qtd <= 0) erro = "Informe uma quantidade maior que zero.";
        else if (unidade.inteira && !Number.isInteger(item.qtd)) erro = `Use quantidade inteira para ${unidade.sigla}.`;
        else if (item.qtd > estoque) erro = `Só há ${lib.quantidade(estoque)} ${unidade.sigla} em estoque.`;

        const aviso = item.tr.querySelector(".limite");
        aviso.textContent = erro;
        aviso.classList.toggle("oculto", !erro);
        input.setAttribute("aria-invalid", String(Boolean(erro)));
        item.tr.querySelector(".subtotal").textContent =
            erro ? "—" : lib.dinheiro(lib.centavos(item.qtd * Number(item.produto.preco_venda)));
        return erro;
    }

    function soma() {
        let s = 0;
        for (const { produto, qtd } of itens.values()) {
            if (Number.isFinite(qtd) && qtd > 0) s += qtd * Number(produto.preco_venda);
        }
        return lib.centavos(s);
    }

    function lerDesconto() {
        return desconto.value.trim() === "" ? 0 : lib.numero(desconto.value);
    }

    function atualizarTotal() {
        const s = soma();
        const d = lerDesconto();
        subtotalEl.textContent = lib.dinheiro(s);
        total.textContent = lib.dinheiro(Number.isFinite(d) ? Math.max(s - d, 0) : s);
        const temItens = itens.size > 0;
        tabela.classList.toggle("oculto", !temItens);
        vazio.classList.toggle("oculto", temItens);
    }

    desconto.addEventListener("input", () => {
        desconto.removeAttribute("aria-invalid");
        atualizarTotal();
    });

    /* ---- Registrar ---- */

    dialog.querySelector("form").addEventListener("submit", async (e) => {
        e.preventDefault();
        gaveta.erro("");

        if (!cliente) {
            gaveta.erro("Escolha o cliente da venda ou use “Vender sem identificar”.");
            inputCliente.focus();
            return;
        }
        if (itens.size === 0) {
            gaveta.erro("Adicione pelo menos um produto.");
            inputProduto.focus();
            return;
        }
        for (const item of itens.values()) {
            const erro = validarItem(item);
            if (erro) {
                gaveta.erro(`${item.produto.nome}: ${erro}`);
                item.tr.querySelector("input").focus();
                return;
            }
        }
        const d = lerDesconto();
        if (!Number.isFinite(d) || d < 0 || d > soma()) {
            gaveta.erro("O desconto deve ser zero ou mais e não pode passar da soma dos produtos.");
            desconto.setAttribute("aria-invalid", "true");
            desconto.focus();
            return;
        }

        gaveta.ocupado(true);
        const result = await lib.post("criar_venda", {
            id_cliente: cliente.id,
            desconto: d,
            itens: [...itens.values()].map((i) => ({ id_produto: i.produto.id, nome: i.produto.nome, quantidade: i.qtd })),
        });
        gaveta.ocupado(false);

        if (!result.ok) {
            gaveta.erro(result.message);
            return;
        }

        const { id } = await lib.lerJson(result, {});
        gaveta.fechar();
        lib.aviso(`Venda nº ${id} registrada. Os produtos ficam reservados até o pagamento.`);
        aoRegistrar(id);
    });

    /* ---- Abrir ---- */

    return function abrir() {
        itens.clear();
        tbody.innerHTML = "";
        desconto.value = "";
        desconto.removeAttribute("aria-invalid");
        definirCliente(undefined);
        atualizarTotal();
        gaveta.abrir();
        inputCliente.focus();
    };
}
