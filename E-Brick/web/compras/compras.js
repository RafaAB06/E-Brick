import * as lib from "/lib.js";
import { iniciarFormCompra } from "./form_compra.js";

await lib.montarLayout("compras");

const $ = (id) => document.getElementById(id);

/* ---- Listagem ---------------------------------------------------------- */

const listagem = new lib.Listagem({
    raiz: $("listagem"),
    endpoint: "buscar_compras",
    placeholder: "Buscar por fornecedor, CNPJ, nº ou observação",
    filtro: {
        nome: "Situação",
        opcoes: [
            { id: "", nome: "Todas" },
            { id: "ABERTA", nome: "Aguardando recebimento" },
            { id: "RECEBIDA", nome: "Recebidas" },
            { id: "CANCELADA", nome: "Canceladas" },
        ],
    },
    ordens: [
        { id: "data", nome: "Mais recentes" },
        { id: "antigas", nome: "Mais antigas" },
        { id: "status", nome: "Situação" },
        { id: "fornecedor", nome: "Fornecedor" },
        { id: "valor", nome: "Maior valor" },
    ],
    colunas: [
        { titulo: "Nº" },
        { titulo: "Data", classe: "opcional" },
        { titulo: "Fornecedor" },
        { titulo: "Itens", classe: "dir opcional" },
        { titulo: "Total", classe: "dir" },
        { titulo: "Situação" },
    ],
    linha: (c) => `
        <td class="codigo">${c.id}</td>
        <td class="num">${lib.formatarData(c.data_compra)}</td>
        <td><span class="principal">${lib.esc(c.fornecedor.razao_social)}</span>
            <span class="secundario">${lib.esc(c.fornecedor.nome_fantasia ?? c.fornecedor.cnpj ?? "")}<span class="so-estreito"> · ${lib.formatarData(c.data_compra)}</span></span></td>
        <td class="num">${c.qtd_itens}</td>
        <td class="num">${lib.dinheiro(c.total)}</td>
        <td>${lib.selo(lib.situacaoCompra(c.status))}</td>`,
    classeLinha: (c) => (c.status === "CANCELADA" ? "inativo" : ""),
    aoAbrir: (c) => abrirDetalhe(c.id),
    vazio: {
        titulo: "Nenhuma compra registrada",
        texto: "Use “Nova compra” para registrar o primeiro pedido a um fornecedor.",
        busca: "Tente parte do nome do fornecedor, só os números do CNPJ ou o nº da compra.",
    },
});

// Link do painel inicial: /compras/index.html#aguardando
if (location.hash === "#aguardando") listagem.definirFiltro("ABERTA");

/* ---- Nova / editar compra --------------------------------------------- */

const form = iniciarFormCompra({
    aoSalvar: () => listagem.recarregar(),
});
$("nova").innerHTML = `${lib.icones.mais}Nova compra`;
$("nova").addEventListener("click", () => form.nova());

/* ---- Detalhe: receber, editar, cancelar ------------------------------- */

const dialog = $("gaveta-detalhe");
const gaveta = new lib.Gaveta(dialog);
const receber = $("receber-compra");
const editar = $("editar-compra");
const cancelar = $("cancelar-compra");
let compraAtual = null;

receber.innerHTML = `${lib.icones.check}Confirmar recebimento`;
editar.innerHTML = `${lib.icones.lapis}Editar`;

const TEXTO_SITUACAO = {
    ABERTA: { classe: "alerta", texto: "Aguardando a mercadoria. Ao confirmar o recebimento, as quantidades entram no estoque. Até lá, a compra pode ser editada." },
    RECEBIDA: { classe: "ok", texto: "Recebida: os produtos entraram no estoque. Cancelar agora retira essas quantidades do estoque, se elas ainda não tiverem sido vendidas." },
    CANCELADA: { classe: "", texto: "Compra cancelada. Nada desta compra conta no estoque." },
};

async function abrirDetalhe(id) {
    compraAtual = null;
    $("titulo-detalhe").textContent = `Compra nº ${id}`;
    $("data-detalhe").textContent = "";
    $("fornecedor-detalhe").textContent = "";
    $("cnpj-detalhe").textContent = "";
    $("status-detalhe").innerHTML = "";
    $("total-detalhe").textContent = "";
    $("observacao-detalhe").textContent = "";
    $("situacao-detalhe").textContent = "";
    $("itens-detalhe").innerHTML = `<tr class="carregando"><td colspan="5"><span></span></td></tr>`;
    [receber, editar, cancelar].forEach((b) => b.classList.add("oculto"));
    gaveta.abrir();

    const result = await lib.post("buscar_compra", { id_compra: id });
    if (!result.ok) {
        gaveta.erro(result.message);
        $("itens-detalhe").innerHTML = "";
        return;
    }
    const c = await lib.lerJson(result, null);
    compraAtual = c;

    const s = lib.situacaoCompra(c.status);
    $("data-detalhe").textContent = `${lib.formatarData(c.data_compra)} · registrada por ${c.usuario}`;
    $("fornecedor-detalhe").textContent = c.fornecedor.razao_social;
    $("cnpj-detalhe").textContent = c.fornecedor.cnpj ? `CNPJ ${c.fornecedor.cnpj}` : (c.fornecedor.nome_fantasia ?? "");
    $("status-detalhe").innerHTML = lib.selo(s);
    $("total-detalhe").textContent = lib.dinheiro(c.total);
    $("observacao-detalhe").textContent = c.observacao ? `Observação: ${c.observacao}` : "";

    const nota = $("situacao-detalhe");
    nota.className = `nota ${TEXTO_SITUACAO[c.status]?.classe ?? ""}`;
    nota.textContent = TEXTO_SITUACAO[c.status]?.texto ?? "";

    $("itens-detalhe").innerHTML = c.itens.map((i) => `
        <tr>
            <td><span class="principal">${lib.esc(i.produto)}</span><span class="secundario codigo">${lib.esc(i.codigo)}</span></td>
            <td class="dir num">${lib.quantidade(i.quantidade)} ${lib.esc(i.unidade)}</td>
            <td class="dir num opcional">${lib.dinheiro(i.valor_unitario)}</td>
            <td class="dir num opcional">${Number(i.desconto) ? `− ${lib.dinheiro(i.desconto)}` : "—"}</td>
            <td class="dir num">${lib.dinheiro(i.subtotal)}</td>
        </tr>`).join("");

    const aberta = c.status === "ABERTA";
    receber.classList.toggle("oculto", !aberta);
    editar.classList.toggle("oculto", !aberta);
    cancelar.classList.toggle("oculto", c.status === "CANCELADA");
    cancelar.textContent = c.status === "RECEBIDA" ? "Cancelar e estornar" : "Cancelar compra";
    if (aberta) receber.focus();
}

async function executar(endpoint, mensagemSucesso) {
    gaveta.erro("");
    gaveta.ocupado(true);
    const result = await lib.post(endpoint, { id_compra: compraAtual.id });
    gaveta.ocupado(false);

    if (!result.ok) {
        gaveta.erro(result.message);
        return;
    }
    gaveta.fechar();
    lib.aviso(mensagemSucesso);
    listagem.recarregar();
}

dialog.querySelector("form").addEventListener("submit", (e) => {
    e.preventDefault();
    if (compraAtual?.status !== "ABERTA") return;
    executar("receber_compra", `Recebimento da compra nº ${compraAtual.id} confirmado. Os produtos entraram no estoque.`);
});

editar.addEventListener("click", () => {
    if (compraAtual?.status !== "ABERTA") return;
    gaveta.fechar();
    form.editar(compraAtual);
});

lib.botaoConfirmacao(cancelar, "Confirmar cancelamento", () => {
    const recebida = compraAtual.status === "RECEBIDA";
    return executar("cancelar_compra", recebida
        ? `Compra nº ${compraAtual.id} cancelada. As quantidades saíram do estoque.`
        : `Compra nº ${compraAtual.id} cancelada.`);
});

listagem.recarregar();
