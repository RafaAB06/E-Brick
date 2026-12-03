import * as lib from "/lib.js";
import { iniciarNovaVenda } from "./nova_venda.js";

await lib.montarLayout("vendas");

const $ = (id) => document.getElementById(id);
const nomeCliente = (v) => v.cliente?.nome ?? "Consumidor não identificado";

/* ---- Listagem ---------------------------------------------------------- */

const listagem = new lib.Listagem({
    raiz: $("listagem"),
    endpoint: "buscar_vendas",
    placeholder: "Buscar por cliente, CPF, CNPJ ou nº",
    filtro: {
        nome: "Situação",
        opcoes: [
            { id: "", nome: "Todas" },
            { id: "ABERTA", nome: "Aguardando pagamento" },
            { id: "FINALIZADA", nome: "Pagas" },
            { id: "CANCELADA", nome: "Canceladas" },
        ],
    },
    ordens: [
        { id: "data", nome: "Mais recentes" },
        { id: "antigas", nome: "Mais antigas" },
        { id: "status", nome: "Situação" },
        { id: "cliente", nome: "Cliente" },
        { id: "valor", nome: "Maior valor" },
    ],
    colunas: [
        { titulo: "Nº" },
        { titulo: "Data", classe: "opcional" },
        { titulo: "Cliente" },
        { titulo: "Total", classe: "dir" },
        { titulo: "Situação" },
    ],
    linha: (v) => {
        const s = lib.situacaoVenda(v.status);
        const parcial = v.status === "ABERTA" && Number(v.total_pago) > 0;
        return `
            <td class="codigo">${v.id}</td>
            <td class="num">${lib.formatarData(v.data_venda)}</td>
            <td><span class="principal">${lib.esc(nomeCliente(v))}</span>
                <span class="secundario codigo">${lib.esc(lib.documento(v.cliente).valor)}<span class="so-estreito"> ${lib.formatarData(v.data_venda)}</span></span></td>
            <td class="num">${lib.dinheiro(v.total)}${parcial ? `<span class="secundario">falta ${lib.dinheiro(v.saldo)}</span>` : ""}</td>
            <td>${lib.selo(s)}</td>`;
    },
    classeLinha: (v) => (v.status === "CANCELADA" ? "inativo" : ""),
    aoAbrir: (v) => abrirVenda(v.id),
    vazio: {
        titulo: "Nenhuma venda registrada",
        texto: "Use “Nova venda” para registrar a primeira.",
        busca: "Tente parte do nome do cliente, só os números do documento ou o nº da venda.",
    },
});

// Link do painel inicial: /vendas/index.html#abertas
if (location.hash === "#abertas") listagem.definirFiltro("ABERTA");

/* ---- Nova venda -------------------------------------------------------- */

// Depois de registrar, já abre a venda para receber o pagamento.
const abrirNovaVenda = iniciarNovaVenda({
    aoRegistrar: (id) => {
        listagem.recarregar();
        abrirVenda(id);
    },
});
$("nova").innerHTML = `${lib.icones.mais}Nova venda`;
$("nova").addEventListener("click", abrirNovaVenda);

/* ---- Detalhe: receber pagamento ou cancelar --------------------------- */

const dialog = $("gaveta-venda");
const gaveta = new lib.Gaveta(dialog);
const receber = $("receber");
const cancelar = $("cancelar-venda");
const valorPagamento = $("valor-pagamento");
let vendaAtual = null;

$("formas").innerHTML = lib.FORMAS_PAGAMENTO.map((f, i) => `
    <label><input type="radio" name="forma" value="${f.id}"${i === 0 ? " checked" : ""}><span>${f.nome}</span></label>`).join("");

function atualizarBotaoReceber() {
    const valor = lib.numero(valorPagamento.value);
    receber.textContent = Number.isFinite(valor) && valor > 0 ? `Receber ${lib.dinheiro(valor)}` : "Receber";
}
valorPagamento.addEventListener("input", () => {
    valorPagamento.removeAttribute("aria-invalid");
    atualizarBotaoReceber();
});

async function abrirVenda(id) {
    vendaAtual = null;
    $("titulo-venda").textContent = `Venda nº ${id}`;
    ["data-venda", "cliente-venda", "documento-venda", "situacao-venda"].forEach((c) => { $(c).textContent = ""; });
    $("status-venda").innerHTML = "";
    $("totais-venda").innerHTML = "";
    $("itens-venda").innerHTML = `<tr class="carregando"><td colspan="3"><span></span></td></tr>`;
    $("pagamentos").classList.add("oculto");
    $("receber-pagamento").classList.add("oculto");
    receber.classList.add("oculto");
    cancelar.classList.add("oculto");
    gaveta.abrir();

    const result = await lib.post("buscar_venda", { id_venda: id });
    if (!result.ok) {
        gaveta.erro(result.message);
        $("itens-venda").innerHTML = "";
        return;
    }
    const v = await lib.lerJson(result, null);
    vendaAtual = v;

    const s = lib.situacaoVenda(v.status);
    const doc = lib.documento(v.cliente);
    $("data-venda").textContent = `${lib.formatarData(v.data_venda)} · vendida por ${v.usuario}`;
    $("cliente-venda").textContent = nomeCliente(v);
    $("documento-venda").textContent = doc.valor ? `${doc.tipo} ${doc.valor}` : "";
    $("status-venda").innerHTML = lib.selo(s);

    $("itens-venda").innerHTML = v.itens.map((i) => `
        <tr>
            <td><span class="principal">${lib.esc(i.produto)}</span>
                <span class="secundario codigo">${lib.esc(i.codigo)} · ${lib.dinheiro(i.valor_unitario)} / ${lib.esc(i.unidade)}</span></td>
            <td class="dir num">${lib.quantidade(i.quantidade)} ${lib.esc(i.unidade)}</td>
            <td class="dir num">${lib.dinheiro(i.subtotal)}</td>
        </tr>`).join("");

    const linhas = [];
    if (Number(v.desconto) > 0) {
        linhas.push(["Soma dos produtos", lib.dinheiro(v.subtotal)]);
        linhas.push(["Desconto", `− ${lib.dinheiro(v.desconto)}`]);
    }
    linhas.push(["Total", lib.dinheiro(v.total), "destaque"]);
    if (v.status === "ABERTA" && Number(v.total_pago) > 0) {
        linhas.push(["Já pago", lib.dinheiro(v.total_pago)]);
        linhas.push(["Falta pagar", lib.dinheiro(v.saldo), "destaque"]);
    }
    $("totais-venda").innerHTML = linhas.map(([rotulo, valor, classe]) =>
        `<tr class="${classe ?? ""}"><td colspan="2">${rotulo}</td><td class="dir num">${valor}</td></tr>`).join("");

    if (v.pagamentos.length) {
        $("pagamentos").classList.remove("oculto");
        $("lista-pagamentos").innerHTML = v.pagamentos.map((p) => `
            <li><span>${lib.esc(lib.nomePagamento(p.forma_pagamento))} <span class="mudo">· ${lib.formatarData(p.data_pagamento)}</span></span>
                <strong>${lib.dinheiro(p.valor)}</strong></li>`).join("");
    }

    const aberta = v.status === "ABERTA";
    const nota = $("situacao-venda");
    nota.className = "nota";
    if (v.status === "FINALIZADA") {
        nota.classList.add("ok");
        nota.textContent = "Venda paga. Cancelar devolve os produtos ao estoque; o valor pago deve ser devolvido ao cliente.";
    } else if (v.status === "CANCELADA") {
        nota.textContent = "Venda cancelada. Os produtos voltaram para o estoque.";
    } else {
        nota.classList.add("alerta");
        nota.textContent = "Os produtos já estão reservados no estoque. A venda é concluída quando os pagamentos cobrirem o total.";
    }

    $("receber-pagamento").classList.toggle("oculto", !aberta);
    receber.classList.toggle("oculto", !aberta);
    cancelar.classList.toggle("oculto", v.status === "CANCELADA");
    if (aberta) {
        dialog.querySelector('input[name="forma"]').checked = true;
        valorPagamento.value = String(Number(v.saldo).toFixed(2)).replace(".", ",");
        atualizarBotaoReceber();
        receber.focus();
    }
}

dialog.querySelector("form").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (vendaAtual?.status !== "ABERTA") return;
    gaveta.erro("");

    const valor = lib.numero(valorPagamento.value);
    const saldo = Number(vendaAtual.saldo);
    if (saldo > 0 && (!Number.isFinite(valor) || valor <= 0 || lib.centavos(valor) > saldo)) {
        gaveta.erro(`Informe um valor maior que zero e até ${lib.dinheiro(saldo)}.`);
        valorPagamento.setAttribute("aria-invalid", "true");
        valorPagamento.focus();
        return;
    }

    const forma = dialog.querySelector('input[name="forma"]:checked').value;
    gaveta.ocupado(true);
    const result = await lib.post("pagar_venda", {
        id_venda: vendaAtual.id,
        forma_pagamento: forma,
        valor: saldo > 0 ? lib.centavos(valor) : undefined,
    });
    gaveta.ocupado(false);

    if (!result.ok) {
        gaveta.erro(result.message);
        return;
    }
    const r = await lib.lerJson(result, {});
    listagem.recarregar();
    if (r.status === "FINALIZADA") {
        gaveta.fechar();
        lib.aviso(`Venda nº ${vendaAtual.id} paga.`);
    } else {
        lib.aviso(`Pagamento registrado. Falta ${lib.dinheiro(r.saldo)}.`);
        abrirVenda(vendaAtual.id);
    }
});

lib.botaoConfirmacao(cancelar, "Confirmar cancelamento", async () => {
    gaveta.ocupado(true);
    const result = await lib.post("cancelar_venda", { id_venda: vendaAtual.id });
    gaveta.ocupado(false);

    if (!result.ok) {
        gaveta.erro(result.message);
        return;
    }
    gaveta.fechar();
    lib.aviso(`Venda nº ${vendaAtual.id} cancelada. Os produtos voltaram para o estoque.`);
    listagem.recarregar();
});

listagem.recarregar();
