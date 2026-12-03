import * as lib from "/lib.js";

/* ==========================================================================
   Gaveta "Nova compra" / "Editar compra"
   Fornecedor + produtos (quantidade, custo unitário, desconto) + observação.
   ========================================================================== */

export function iniciarFormCompra({ aoSalvar }) {
    const $ = (id) => document.getElementById(id);
    const dialog = $("gaveta-compra");
    const gaveta = new lib.Gaveta(dialog);
    const escolhido = $("fornecedor-escolhido");
    const seletorFornecedor = $("seletor-fornecedor");
    const inputProduto = document.querySelector("#seletor-produto input");
    const tbody = $("itens");
    const vazio = $("itens-vazio");
    const tabela = tbody.closest("table");
    const total = $("total");
    const observacao = $("observacao");
    const salvar = $("salvar-compra");

    let fornecedor = null;
    let idCompra = null; // null = nova compra
    /** id do produto -> { produto, qtd, valor, desconto, tr } */
    const itens = new Map();

    /* ---- Fornecedor ---- */

    new lib.Seletor({
        raiz: seletorFornecedor,
        buscar: (termo) => lib.buscarEm("buscar_fornecedores", termo),
        renderizar: (f) => `
            <span><span class="principal">${lib.esc(f.razao_social)}</span>
                  <span class="secundario">${lib.esc(f.nome_fantasia ?? "")}${f.cidade ? ` · ${lib.esc(f.cidade)}/${lib.esc(f.estado ?? "")}` : ""}</span></span>
            <span class="lado codigo">${lib.esc(f.cnpj ?? "")}</span>`,
        aoEscolher: (f) => definirFornecedor(f),
    });

    function definirFornecedor(f) {
        fornecedor = f;
        if (f) gaveta.erro("");
        seletorFornecedor.classList.toggle("oculto", f !== null);
        escolhido.classList.toggle("oculto", f === null);
        if (!f) {
            escolhido.innerHTML = "";
            return;
        }
        escolhido.innerHTML = `
            <div><span class="principal">${lib.esc(f.razao_social)}</span>
                 <span class="secundario">${f.cnpj ? `CNPJ ${lib.esc(f.cnpj)}` : lib.esc(f.nome_fantasia ?? "")}</span></div>
            <button type="button" class="botao botao-fantasma">Trocar</button>`;
        escolhido.querySelector("button").addEventListener("click", () => {
            definirFornecedor(null);
            seletorFornecedor.querySelector("input").focus();
        });
    }

    /* ---- Produtos ---- */

    new lib.Seletor({
        raiz: $("seletor-produto"),
        buscar: (termo) => lib.buscarEm("buscar_produtos", termo),
        renderizar: (p) => `
            <span><span class="principal">${lib.esc(p.nome)}</span>
                  <span class="secundario codigo">${lib.esc(p.codigo)}</span></span>
            <span class="lado">${p.ultimo_custo != null ? `Último custo ${lib.dinheiro(p.ultimo_custo)}` : "Sem compras anteriores"}
                  <span class="secundario">${lib.quantidade(p.qtd_estoque)} ${lib.esc(p.unidade.sigla)} em estoque</span></span>`,
        aoEscolher: (p) => adicionarItem({
            id: p.id,
            nome: p.nome,
            codigo: p.codigo,
            sigla: p.unidade.sigla,
            inteira: p.unidade.inteira,
        }, { qtd: 1, valor: p.ultimo_custo, desconto: 0 }),
    });

    const paraTexto = (n) => (n == null || n === "" ? "" : String(Number(n)).replace(".", ","));

    function adicionarItem(produto, valores, focar = true) {
        gaveta.erro("");
        if (itens.has(produto.id)) {
            const input = itens.get(produto.id).tr.querySelector("[data-campo=qtd]");
            input.focus();
            input.select();
            return;
        }

        const tr = document.createElement("tr");
        tr.innerHTML = `
            <td><span class="principal">${lib.esc(produto.nome)}</span><span class="secundario codigo">${lib.esc(produto.codigo)}</span>
                <span class="limite oculto"></span></td>
            <td>
                <label class="qtd">
                    <span class="sr">Quantidade de ${lib.esc(produto.nome)}</span>
                    <input data-campo="qtd" class="estreito" inputmode="decimal" autocomplete="off">
                    <span class="mudo">${lib.esc(produto.sigla)}</span>
                </label>
            </td>
            <td>
                <label class="qtd">
                    <span class="sr">Custo unitário de ${lib.esc(produto.nome)} em reais</span>
                    <input data-campo="valor" class="estreito" inputmode="decimal" autocomplete="off" placeholder="0,00">
                </label>
            </td>
            <td class="opcional">
                <label class="qtd">
                    <span class="sr">Desconto em reais no item ${lib.esc(produto.nome)}</span>
                    <input data-campo="desconto" class="estreito" inputmode="decimal" autocomplete="off" placeholder="0,00">
                </label>
            </td>
            <td class="dir num subtotal"></td>
            <td class="dir"><button type="button" class="botao botao-fantasma botao-icone" aria-label="Remover ${lib.esc(produto.nome)}">${lib.icones.fechar}</button></td>`;

        const item = { produto, tr };
        itens.set(produto.id, item);
        tbody.append(tr);

        const campo = (nome) => tr.querySelector(`[data-campo=${nome}]`);
        campo("qtd").value = paraTexto(valores.qtd);
        campo("valor").value = paraTexto(valores.valor);
        campo("desconto").value = Number(valores.desconto) ? paraTexto(valores.desconto) : "";

        tr.addEventListener("input", () => {
            validarItem(item);
            atualizarTotal();
        });
        tr.querySelector("button").addEventListener("click", () => {
            itens.delete(produto.id);
            tr.remove();
            atualizarTotal();
            inputProduto.focus();
        });

        validarItem(item, false);
        atualizarTotal();
        if (focar) {
            // Sem custo anterior, o próximo passo é digitar o custo.
            const proximo = valores.valor == null ? campo("valor") : campo("qtd");
            proximo.focus();
            proximo.select();
        }
    }

    /** Lê os campos do item; devolve a mensagem de erro ou "". */
    function validarItem(item, mostrar = true) {
        const campo = (nome) => item.tr.querySelector(`[data-campo=${nome}]`);
        const qtd = lib.numero(campo("qtd").value);
        const valor = lib.numero(campo("valor").value);
        const desconto = campo("desconto").value.trim() === "" ? 0 : lib.numero(campo("desconto").value);

        item.qtd = qtd;
        item.valor = valor;
        item.desconto = desconto;

        let erro = "";
        let invalido = null;
        if (!Number.isFinite(qtd) || qtd <= 0) {
            erro = "Informe uma quantidade maior que zero.";
            invalido = "qtd";
        } else if (item.produto.inteira && !Number.isInteger(qtd)) {
            erro = `Use quantidade inteira para ${item.produto.sigla}.`;
            invalido = "qtd";
        } else if (!Number.isFinite(valor) || valor < 0) {
            erro = "Informe o custo unitário (pode ser 0).";
            invalido = "valor";
        } else if (!Number.isFinite(desconto) || desconto < 0) {
            erro = "O desconto deve ser zero ou mais.";
            invalido = "desconto";
        } else if (desconto > qtd * valor + 1e-9) {
            erro = "O desconto não pode passar do valor do item.";
            invalido = "desconto";
        }

        ["qtd", "valor", "desconto"].forEach((n) =>
            campo(n).setAttribute("aria-invalid", String(mostrar && n === invalido)));
        const aviso = item.tr.querySelector(".limite");
        aviso.textContent = mostrar ? erro : "";
        aviso.classList.toggle("oculto", !mostrar || !erro);

        item.tr.querySelector(".subtotal").textContent = erro ? "—" : lib.dinheiro(lib.centavos(qtd * valor - desconto));
        return erro;
    }

    function atualizarTotal() {
        let soma = 0;
        for (const item of itens.values()) {
            if (Number.isFinite(item.qtd) && Number.isFinite(item.valor) && Number.isFinite(item.desconto)) {
                soma += Math.max(item.qtd * item.valor - item.desconto, 0);
            }
        }
        total.textContent = lib.dinheiro(lib.centavos(soma));
        const temItens = itens.size > 0;
        tabela.classList.toggle("oculto", !temItens);
        vazio.classList.toggle("oculto", temItens);
    }

    /* ---- Salvar ---- */

    dialog.querySelector("form").addEventListener("submit", async (e) => {
        e.preventDefault();
        gaveta.erro("");

        if (!fornecedor) {
            gaveta.erro("Escolha o fornecedor da compra.");
            seletorFornecedor.querySelector("input").focus();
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
                item.tr.querySelector("[aria-invalid=true]")?.focus();
                return;
            }
        }

        const dados = {
            id_fornecedor: fornecedor.id,
            observacao: observacao.value.trim(),
            itens: [...itens.values()].map((i) => ({
                id_produto: i.produto.id,
                nome: i.produto.nome,
                quantidade: i.qtd,
                valor_unitario: i.valor,
                desconto: i.desconto,
            })),
        };
        if (idCompra) dados.id_compra = idCompra;

        gaveta.ocupado(true);
        const result = await lib.post(idCompra ? "atualizar_compra" : "criar_compra", dados);
        gaveta.ocupado(false);

        if (!result.ok) {
            gaveta.erro(result.message);
            return;
        }

        const { id } = await lib.lerJson(result, {});
        gaveta.fechar();
        lib.aviso(idCompra
            ? `Compra nº ${id} atualizada.`
            : `Compra nº ${id} registrada. Confirme o recebimento quando a mercadoria chegar.`);
        aoSalvar(id);
    });

    /* ---- Abrir ---- */

    function limpar() {
        itens.clear();
        tbody.innerHTML = "";
        observacao.value = "";
        definirFornecedor(null);
    }

    return {
        nova() {
            idCompra = null;
            limpar();
            $("titulo-compra").textContent = "Nova compra";
            $("subtitulo-compra").textContent = "Escolha o fornecedor e adicione os produtos.";
            salvar.textContent = "Registrar compra";
            atualizarTotal();
            gaveta.abrir();
            seletorFornecedor.querySelector("input").focus();
        },

        /** Abre com os dados de uma compra em aberto (detalhe vindo de buscar_compra). */
        editar(compra) {
            idCompra = compra.id;
            limpar();
            $("titulo-compra").textContent = `Editar compra nº ${compra.id}`;
            $("subtitulo-compra").textContent = "Ajuste o pedido antes de confirmar o recebimento.";
            salvar.textContent = "Salvar alterações";

            definirFornecedor(compra.fornecedor);
            observacao.value = compra.observacao ?? "";
            for (const i of compra.itens) {
                adicionarItem(
                    { id: i.id_produto, nome: i.produto, codigo: i.codigo, sigla: i.unidade, inteira: i.unidade_inteira },
                    { qtd: i.quantidade, valor: i.valor_unitario, desconto: i.desconto },
                    false);
            }
            atualizarTotal();
            gaveta.abrir();
            inputProduto.focus();
        },
    };
}
