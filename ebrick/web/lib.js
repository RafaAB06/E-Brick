/* ==========================================================================
   &Brick — biblioteca compartilhada do front-end
   Servida pelo FileHandler em /lib.js (junto de /lib.css). Tudo que é usado
   por mais de uma página fica aqui: HTTP, formatação, layout, permissões,
   gaveta, avisos, listagem e seletor com busca.
   ========================================================================== */

const TEMPO_LIMITE_MS = 15000;

/* --------------------------------------------------------------------------
   HTTP
   -------------------------------------------------------------------------- */

/**
 * Faz uma requisição e devolve sempre um objeto, nunca lança exceção:
 * { ok, status, message, response }.
 * Sessão expirada (401): leva ao login. Sem permissão (403): mensagem.
 */
async function requisicao(path, metodo, json) {
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), TEMPO_LIMITE_MS);
    const result = { ok: false, status: 0, message: "", response: null };

    try {
        const opcoes = { method: metodo, signal: controller.signal };
        if (json !== undefined) {
            opcoes.headers = { "Content-Type": "application/json" };
            opcoes.body = JSON.stringify(json);
        }

        const response = await fetch(path, opcoes);
        result.response = response;
        result.status = response.status;

        // Página pedida sem sessão: o servidor redireciona para o login.
        if (response.redirected && new URL(response.url).pathname.startsWith("/login")) {
            irParaLogin();
            result.message = "Sua sessão expirou. Entre novamente.";
            return result;
        }

        result.ok = response.ok;
        if (!response.ok) {
            result.message = (await response.text()) || `Erro ${response.status}`;
            if (response.status === 401 && !path.startsWith("/login")) irParaLogin();
        }
    } catch (error) {
        result.message = error.name === "AbortError"
            ? "O servidor demorou para responder. Tente novamente."
            : "Não foi possível falar com o servidor. Verifique se ele está em execução.";
    } finally {
        clearTimeout(timeout);
    }

    return result;
}

function irParaLogin() {
    setTimeout(() => { window.location.href = "/login/index.html"; }, 1200);
}

export const get = (path) => requisicao(path, "GET");
export const post = (path, json) => requisicao(path, "POST", json ?? {});

/** Lê o JSON de uma resposta já validada; devolve `padrao` se não for possível. */
export async function lerJson(result, padrao = []) {
    if (!result.ok || !result.response) return padrao;
    try {
        return await result.response.json();
    } catch {
        return padrao;
    }
}

/* --------------------------------------------------------------------------
   Segurança e formatação
   -------------------------------------------------------------------------- */

const ENTIDADES = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };

/** Escapa texto vindo do banco antes de ir para innerHTML. */
export function esc(valor) {
    return String(valor ?? "").replace(/[&<>"']/g, (c) => ENTIDADES[c]);
}

export const digitos = (valor) => String(valor ?? "").replace(/\D/g, "");

const fmtDinheiro = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const fmtQtd = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 3 });
const fmtData = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit", year: "numeric" });
const fmtHora = new Intl.DateTimeFormat("pt-BR", { hour: "2-digit", minute: "2-digit" });

export const dinheiro = (v) => fmtDinheiro.format(Number(v) || 0);
export const quantidade = (v) => fmtQtd.format(Number(v) || 0);

/** Arredonda para centavos do mesmo jeito que o banco (meio para cima). */
export const centavos = (v) => Math.round((Number(v) + Number.EPSILON) * 100) / 100;

export function formatarData(valor) {
    const d = new Date(valor);
    if (Number.isNaN(d.getTime())) return "";
    return `${fmtData.format(d)} às ${fmtHora.format(d)}`;
}

export function formatarCPF(cpf) {
    return digitos(cpf).replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, "$1.$2.$3-$4");
}

export function formatarCNPJ(cnpj) {
    return digitos(cnpj).replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, "$1.$2.$3/$4-$5");
}

export function formatarTelefone(telefone) {
    const d = digitos(telefone);
    if (d.length === 11) return d.replace(/^(\d{2})(\d{5})(\d{4})$/, "($1) $2-$3");
    if (d.length === 10) return d.replace(/^(\d{2})(\d{4})(\d{4})$/, "($1) $2-$3");
    return d;
}

/** CPF ou CNPJ de um cliente, já formatado. */
export function documento(cliente) {
    if (!cliente?.documento) return { tipo: "", valor: "" };
    return cliente.tipo_pessoa === "PJ"
        ? { tipo: "CNPJ", valor: formatarCNPJ(cliente.documento) }
        : { tipo: "CPF", valor: formatarCPF(cliente.documento) };
}

/** Lê um número digitado (aceita vírgula). NaN se vazio ou inválido. */
export function numero(texto) {
    const limpo = String(texto ?? "").trim().replace(/\s/g, "");
    if (!limpo) return NaN;
    // "1.234,56" -> 1234.56 ; "12,5" -> 12.5 ; "12.5" -> 12.5
    const normal = limpo.includes(",") ? limpo.replace(/\./g, "").replace(",", ".") : limpo;
    return /^-?\d+(\.\d+)?$/.test(normal) ? Number(normal) : NaN;
}

/* --------------------------------------------------------------------------
   Situações e formas de pagamento (valores do banco)
   -------------------------------------------------------------------------- */

const SITUACOES_VENDA = {
    ABERTA: { nome: "Aguardando pagamento", curto: "Em aberto", classe: "selo-aberta" },
    FINALIZADA: { nome: "Paga", curto: "Paga", classe: "selo-paga" },
    CANCELADA: { nome: "Cancelada", curto: "Cancelada", classe: "selo-cancelada" },
};

const SITUACOES_COMPRA = {
    ABERTA: { nome: "Aguardando recebimento", curto: "Aguardando", classe: "selo-aberta" },
    RECEBIDA: { nome: "Recebida", curto: "Recebida", classe: "selo-paga" },
    CANCELADA: { nome: "Cancelada", curto: "Cancelada", classe: "selo-cancelada" },
};

export const situacaoVenda = (status) => ({ id: status, ...(SITUACOES_VENDA[status] ?? { nome: status, curto: status, classe: "" }) });
export const situacaoCompra = (status) => ({ id: status, ...(SITUACOES_COMPRA[status] ?? { nome: status, curto: status, classe: "" }) });

export function selo(situacao) {
    return `<span class="selo ${situacao.classe}">${esc(situacao.curto)}</span>`;
}

export const FORMAS_PAGAMENTO = [
    { id: "DINHEIRO", nome: "Dinheiro" },
    { id: "PIX", nome: "PIX" },
    { id: "CARTAO_CREDITO", nome: "Crédito" },
    { id: "CARTAO_DEBITO", nome: "Débito" },
    { id: "BOLETO", nome: "Boleto" },
];

export const nomePagamento = (id) => FORMAS_PAGAMENTO.find((f) => f.id === id)?.nome ?? id;

export const UFS = ["AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA", "MT", "MS", "MG", "PA",
    "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO"];

/* --------------------------------------------------------------------------
   Máscaras
   -------------------------------------------------------------------------- */

/**
 * Máscara visual enquanto digita; o servidor recebe e padroniza os dígitos.
 * `tipo` pode ser "cpf" | "cnpj" | "telefone" ou uma função que devolve o
 * tipo atual (campo de documento que alterna entre CPF e CNPJ).
 */
export function aplicarMascara(input, tipo) {
    const tipoAtual = typeof tipo === "function" ? tipo : () => tipo;
    const atualizar = () => { input.value = mascarar(input.value, tipoAtual()); };
    input.addEventListener("input", atualizar);
    input.inputMode = "numeric";
    return atualizar;
}

function mascarar(valor, tipo) {
    const formatar = {
        cpf: (d) => d.slice(0, 11)
            .replace(/^(\d{3})(\d)/, "$1.$2")
            .replace(/^(\d{3})\.(\d{3})(\d)/, "$1.$2.$3")
            .replace(/\.(\d{3})(\d)/, ".$1-$2"),
        cnpj: (d) => d.slice(0, 14)
            .replace(/^(\d{2})(\d)/, "$1.$2")
            .replace(/^(\d{2})\.(\d{3})(\d)/, "$1.$2.$3")
            .replace(/\.(\d{3})(\d)/, ".$1/$2")
            .replace(/(\d{4})(\d)/, "$1-$2"),
        telefone: (d) => {
            d = d.slice(0, 11);
            if (d.length === 0) return "";
            if (d.length <= 2) return d.replace(/^(\d+)/, "($1");
            if (d.length <= 6) return d.replace(/^(\d{2})(\d+)/, "($1) $2");
            if (d.length <= 10) return d.replace(/^(\d{2})(\d{4})(\d+)/, "($1) $2-$3");
            return d.replace(/^(\d{2})(\d{5})(\d+)/, "($1) $2-$3");
        },
    }[tipo];

    return formatar ? formatar(digitos(valor)) : valor;
}

export function debounce(fn, ms = 300) {
    let t;
    const chamar = (...args) => {
        clearTimeout(t);
        t = setTimeout(() => fn(...args), ms);
    };
    chamar.cancelar = () => clearTimeout(t);
    return chamar;
}

/* --------------------------------------------------------------------------
   Ícones (traço único, 24px)
   -------------------------------------------------------------------------- */

const svg = (corpo) =>
    `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${corpo}</svg>`;

export const icones = {
    inicio: svg('<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/><path d="M10 21v-6h4v6"/>'),
    estoque: svg('<path d="M3 21V8l9-5 9 5v13"/><path d="M7 21v-8h10v8"/><path d="M7 17h10"/>'),
    compras: svg('<path d="M3 7h18l-1.5 12.5a1.5 1.5 0 0 1-1.5 1.5H6a1.5 1.5 0 0 1-1.5-1.5z"/><path d="M8 7V5.5a4 4 0 0 1 8 0V7"/><path d="M12 11v6M9 14l3 3 3-3"/>'),
    vendas: svg('<path d="M4 4h16v16l-3-2-3 2-2-2-2 2-3-2-3 2z"/><path d="M8 9h8M8 13h5"/>'),
    clientes: svg('<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.8-3.5 3.4-5.5 6.5-5.5s5.7 2 6.5 5.5"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18.5 14.8c1.6.8 2.6 2.6 3 5.2"/>'),
    fornecedores: svg('<path d="M2 6h11v10H2z"/><path d="M13 9h4.5l3.5 3.5V16h-8"/><circle cx="6" cy="17.5" r="2"/><circle cx="17" cy="17.5" r="2"/>'),
    usuarios: svg('<circle cx="12" cy="8" r="4"/><path d="M4 21c1-4 4.2-6 8-6s7 2 8 6"/>'),
    sair: svg('<path d="M15 4h4v16h-4"/><path d="M10 8l-4 4 4 4"/><path d="M6 12h10"/>'),
    mais: svg('<path d="M12 5v14M5 12h14"/>'),
    busca: svg('<circle cx="11" cy="11" r="6.5"/><path d="m20 20-4.2-4.2"/>'),
    fechar: svg('<path d="M6 6l12 12M18 6 6 18"/>'),
    lixeira: svg('<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>'),
    lapis: svg('<path d="M4 20h4L19 9l-4-4L4 16z"/><path d="m13.5 6.5 4 4"/>'),
    check: svg('<path d="m5 12.5 4.5 4.5L19 7.5"/>'),
    esquerda: svg('<path d="m15 6-6 6 6 6"/>'),
    direita: svg('<path d="m9 6 6 6-6 6"/>'),
};

/* --------------------------------------------------------------------------
   Layout do aplicativo e sessão
   -------------------------------------------------------------------------- */

const FAVICON = "data:image/svg+xml," + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><rect width="32" height="32" rx="5" fill="#f5c400"/>' +
    '<text x="16" y="24" text-anchor="middle" font-family="Bahnschrift,Arial" font-weight="700" font-size="22" fill="#23292e">&amp;</text></svg>');

export function aplicarFavicon() {
    const link = document.createElement("link");
    link.rel = "icon";
    link.href = FAVICON;
    document.head.appendChild(link);
}

/** Usuário logado: { id, login, abas: [{id, nome}], permissoes: [...] }. */
let sessaoAtual = { id: 0, login: "", abas: [], permissoes: [] };

/** O usuário logado tem a permissão? (a tela esconde botões; o servidor confere de novo). */
export const pode = (permissao) => sessaoAtual.permissoes.includes(permissao);
export const sessao = () => sessaoAtual;

/**
 * Monta a barra lateral e a trena em volta do <main class="conteudo"> da página.
 * Devolve a sessão (login, abas e permissões do usuário).
 */
export async function montarLayout(paginaAtiva) {
    aplicarFavicon();

    const main = document.querySelector("main.conteudo");
    const app = document.createElement("div");
    app.className = "app";
    app.innerHTML = `
        <div class="trena" aria-hidden="true"></div>
        <aside class="lateral">
            <a class="marca" href="/inicio/index.html" aria-label="&Brick, página inicial">
                <span class="marca-simbolo" aria-hidden="true">&amp;</span>Brick
            </a>
            <nav class="nav" aria-label="Módulos"></nav>
            <div class="lateral-rodape">
                <p class="usuario"></p>
                <nav class="nav"><a href="/logout">${icones.sair}Sair</a></nav>
            </div>
        </aside>`;
    main.replaceWith(app);
    app.appendChild(main);

    const result = await get("/sessao");
    sessaoAtual = await lerJson(result, sessaoAtual);
    if (!result.ok) aviso(result.message || "Não foi possível carregar os módulos.", "erro");

    if (sessaoAtual.login) {
        app.querySelector(".usuario").innerHTML = `<span>Conectado como </span><strong>${esc(sessaoAtual.login)}</strong>`;
    }

    const itens = [{ id: "inicio", nome: "Início" }, ...sessaoAtual.abas];
    app.querySelector(".nav").innerHTML = itens.map((m) => `
        <a href="/${m.id}/index.html"${m.id === paginaAtiva ? ' aria-current="page"' : ""}>
            ${icones[m.id] ?? ""}${esc(m.nome)}
        </a>`).join("");

    return sessaoAtual;
}

/* --------------------------------------------------------------------------
   Avisos
   -------------------------------------------------------------------------- */

let pilhaAvisos;

export function aviso(mensagem, tipo = "sucesso") {
    if (!pilhaAvisos) {
        pilhaAvisos = document.createElement("div");
        pilhaAvisos.className = "avisos";
        pilhaAvisos.setAttribute("role", "status");
        pilhaAvisos.setAttribute("aria-live", "polite");
        document.body.appendChild(pilhaAvisos);
    }
    const el = document.createElement("div");
    el.className = `aviso ${tipo}`;
    el.textContent = mensagem;
    pilhaAvisos.appendChild(el);

    setTimeout(() => {
        el.classList.add("saindo");
        setTimeout(() => el.remove(), 250);
    }, tipo === "erro" ? 6000 : 3500);
}

/* --------------------------------------------------------------------------
   Gaveta (dialog lateral)
   -------------------------------------------------------------------------- */

export class Gaveta {
    constructor(dialog) {
        this.dialog = dialog;
        this.erroEl = dialog.querySelector(".erro-formulario");

        dialog.querySelectorAll("[data-fechar]").forEach((b) =>
            b.addEventListener("click", () => this.fechar()));
        const xis = dialog.querySelector(".gaveta-topo [data-fechar]");
        if (xis && !xis.innerHTML.trim()) xis.innerHTML = icones.fechar;

        // Clique fora do painel (no backdrop) fecha.
        dialog.addEventListener("click", (e) => {
            if (e.target === dialog) this.fechar();
        });

        dialog.addEventListener("close", () => {
            this.dialog.querySelectorAll(".confirmar").forEach((b) => desarmar(b));
        });
    }

    abrir() {
        this.erro("");
        this.ocupado(false);
        if (!this.dialog.open) this.dialog.showModal();
        const primeiro = this.dialog.querySelector("[autofocus], input:not([type=hidden]):not([disabled]), select:not([disabled]), textarea:not([disabled])");
        primeiro?.focus();
    }

    fechar() {
        if (this.dialog.open) this.dialog.close();
    }

    erro(mensagem) {
        if (this.erroEl) this.erroEl.textContent = mensagem ?? "";
        if (mensagem) this.erroEl?.scrollIntoView({ block: "nearest" });
    }

    ocupado(sim) {
        this.dialog.querySelectorAll(".gaveta-rodape button").forEach((b) => { b.disabled = sim; });
        this.dialog.setAttribute("aria-busy", String(sim));
    }
}

/**
 * Botão destrutivo de dois cliques: o primeiro arma ("Confirmar exclusão"),
 * o segundo executa. Desarma sozinho depois de alguns segundos.
 */
export function botaoConfirmacao(botao, textoConfirmar, acao) {
    botao.addEventListener("click", async () => {
        if (!botao.classList.contains("confirmar")) {
            botao.dataset.textoOriginal = botao.innerHTML;
            botao.classList.add("confirmar");
            botao.textContent = textoConfirmar;
            botao._timer = setTimeout(() => desarmar(botao), 4000);
            return;
        }
        desarmar(botao);
        await acao();
    });
}

function desarmar(botao) {
    clearTimeout(botao._timer);
    botao.classList.remove("confirmar");
    if (botao.dataset.textoOriginal) botao.innerHTML = botao.dataset.textoOriginal;
}

/* --------------------------------------------------------------------------
   Cadastro genérico: adicionar / editar / excluir em uma gaveta
   -------------------------------------------------------------------------- */

/** Erro de validação no navegador, apontando o campo que precisa de ajuste. */
export class ErroValidacao extends Error {
    constructor(mensagem, campo) {
        super(mensagem);
        this.campo = campo;
    }
}

/** Lê um campo obrigatório; lança ErroValidacao se estiver vazio. */
export function obrigatorio(campo, mensagem) {
    const valor = campo.value.trim();
    if (!valor) throw new ErroValidacao(mensagem, campo);
    return valor;
}

export class Cadastro {
    /**
     * @param {object} o
     * @param {HTMLDialogElement} o.dialog
     * @param {{adicionar:string, atualizar:string, excluir:string}} o.endpoints
     * @param {{novo:string, botaoNovo?:string, editar:(item)=>string, subtituloEditar?:(item)=>string}} o.titulos
     * @param {{adicionado:string, salvo:string, excluido:string}} o.textos
     * @param {(item:any|null)=>void} o.preencher   item null = novo cadastro
     * @param {(item:any|null)=>object} o.coletar  devolve o JSON a enviar
     * @param {()=>void} o.aoMudar                 recarrega a listagem
     * @param {{editar?:boolean, excluir?:boolean}} [o.permite] o que o usuário pode fazer
     */
    constructor(o) {
        Object.assign(this, o);
        this.permite = { editar: true, excluir: true, ...(o.permite ?? {}) };
        this.gaveta = new Gaveta(o.dialog);
        this.form = o.dialog.querySelector("form");
        this.campos = o.dialog.querySelector(".gaveta-corpo fieldset");
        this.titulo = o.dialog.querySelector("[data-titulo]");
        this.subtitulo = o.dialog.querySelector("[data-subtitulo]");
        this.salvar = o.dialog.querySelector("[data-salvar]");
        this.excluir = o.dialog.querySelector("[data-excluir]");
        this.item = null;

        if (this.excluir && !this.excluir.innerHTML.trim()) this.excluir.innerHTML = `${icones.lixeira}Excluir`;

        this.form.addEventListener("submit", (e) => {
            e.preventDefault();
            if (!this.somenteLeitura) this.enviar();
        });
        this.form.addEventListener("input", (e) => e.target.removeAttribute?.("aria-invalid"));

        if (this.excluir) botaoConfirmacao(this.excluir, "Confirmar exclusão", () => this.apagar());
    }

    novo() {
        this.abrir(null);
    }

    editar(item) {
        this.abrir(item);
    }

    abrir(item) {
        this.item = item;
        const editando = item !== null;
        this.somenteLeitura = editando && !this.permite.editar;

        this.form.reset();
        this.form.querySelectorAll("[aria-invalid]").forEach((c) => c.removeAttribute("aria-invalid"));
        this.dialog.querySelectorAll(".so-edicao").forEach((el) => el.classList.toggle("oculto", !editando));
        this.dialog.querySelectorAll(".so-novo").forEach((el) => el.classList.toggle("oculto", editando));
        if (this.campos) this.campos.disabled = this.somenteLeitura;

        this.titulo.textContent = editando ? this.titulos.editar(item) : this.titulos.novo;
        if (this.subtitulo) {
            this.subtitulo.textContent = editando ? (this.titulos.subtituloEditar?.(item) ?? "") : "";
            if (this.somenteLeitura) this.subtitulo.textContent += " · somente consulta";
            this.subtitulo.classList.toggle("oculto", !this.subtitulo.textContent);
        }
        this.salvar.textContent = editando ? "Salvar alterações" : this.titulos.botaoNovo ?? "Adicionar";
        this.salvar.classList.toggle("oculto", this.somenteLeitura);
        this.excluir?.classList.toggle("oculto", !editando || !this.permite.excluir);

        this.preencher(item);
        this.gaveta.abrir();
    }

    async enviar() {
        this.gaveta.erro("");
        let json;
        try {
            json = this.coletar(this.item);
        } catch (e) {
            if (!(e instanceof ErroValidacao)) throw e;
            this.gaveta.erro(e.message);
            e.campo?.setAttribute("aria-invalid", "true");
            e.campo?.focus();
            return;
        }

        const editando = this.item !== null;
        if (editando) json.id = this.item.id;

        this.gaveta.ocupado(true);
        const result = await post(editando ? this.endpoints.atualizar : this.endpoints.adicionar, json);
        this.gaveta.ocupado(false);

        if (!result.ok) {
            this.gaveta.erro(result.message);
            return;
        }

        this.gaveta.fechar();
        aviso(editando ? this.textos.salvo : this.textos.adicionado);
        this.aoMudar();
    }

    async apagar() {
        this.gaveta.erro("");
        this.gaveta.ocupado(true);
        const result = await post(this.endpoints.excluir, { id: this.item.id });
        this.gaveta.ocupado(false);

        if (!result.ok) {
            this.gaveta.erro(result.message);
            return;
        }

        this.gaveta.fechar();
        aviso(this.textos.excluido);
        this.aoMudar();
    }
}

/* --------------------------------------------------------------------------
   Listagem genérica: busca, filtro, ordenação, itens por página e paginação
   -------------------------------------------------------------------------- */

const QTDS = [25, 50, 100];
let contadorListagem = 0;

export class Listagem {
    /**
     * @param {object} o
     * @param {HTMLElement} o.raiz        onde a listagem é desenhada
     * @param {string} o.endpoint         ex.: "buscar_produtos"
     * @param {{id:string,nome:string}[]} o.ordens
     * @param {{nome:string, opcoes:{id:string,nome:string}[]}} [o.filtro]  filtro de situação
     * @param {string} o.placeholder      texto da busca
     * @param {{titulo:string,classe?:string}[]} o.colunas
     * @param {(item:any)=>string} o.linha     HTML das <td> (já escapado)
     * @param {(item:any)=>string} [o.classeLinha]
     * @param {(item:any)=>void} o.aoAbrir
     * @param {{titulo:string,texto:string,busca:string}} o.vazio
     */
    constructor(o) {
        Object.assign(this, o);
        this.pagina = 0;
        this.itens = [];
        this.filtros = { pesquisa: "", situacao: "", ordem: o.ordens[0].id, inicio: 0, qtd: QTDS[0] };
        this.id = `lst${++contadorListagem}`;
        this.montar();
    }

    montar() {
        const filtro = this.filtro ? `
            <label class="ordem">${esc(this.filtro.nome)}
                <select class="entrada" data-filtro>
                    ${this.filtro.opcoes.map((o) => `<option value="${esc(o.id)}">${esc(o.nome)}</option>`).join("")}
                </select>
            </label>` : "";

        this.raiz.innerHTML = `
            <div class="ferramentas">
                <label class="busca">
                    <span class="sr">Buscar</span>
                    ${icones.busca}
                    <input class="entrada" type="search" placeholder="${esc(this.placeholder)}" autocomplete="off">
                </label>
                ${filtro}
                <label class="ordem">Ordenar por
                    <select class="entrada" data-ordem>
                        ${this.ordens.map((o) => `<option value="${esc(o.id)}">${esc(o.nome)}</option>`).join("")}
                    </select>
                </label>
                <div class="segmentos" role="radiogroup" aria-label="Itens por página">
                    ${QTDS.map((q, i) => `
                        <label><input type="radio" name="${this.id}-qtd" value="${q}"${i === 0 ? " checked" : ""}><span>${q}</span></label>`).join("")}
                </div>
            </div>
            <div class="tabela-moldura">
                <table class="tabela-acao">
                    <thead><tr>${this.colunas.map((c) => `<th class="${c.classe ?? ""}">${esc(c.titulo)}</th>`).join("")}</tr></thead>
                    <tbody></tbody>
                </table>
            </div>
            <div class="paginacao">
                <span class="info"></span>
                <div>
                    <button type="button" class="botao" data-pag="-1">${icones.esquerda}Anterior</button>
                    <button type="button" class="botao" data-pag="1">Próxima${icones.direita}</button>
                </div>
            </div>`;

        this.tbody = this.raiz.querySelector("tbody");
        this.info = this.raiz.querySelector(".paginacao .info");
        this.btAnterior = this.raiz.querySelector('[data-pag="-1"]');
        this.btProxima = this.raiz.querySelector('[data-pag="1"]');

        const busca = this.raiz.querySelector(".busca input");
        const buscar = () => {
            if (busca.value.trim() === this.filtros.pesquisa) return;
            this.filtros.pesquisa = busca.value.trim();
            this.irPara(0);
        };
        busca.addEventListener("input", debounce(buscar, 300));
        busca.addEventListener("keydown", (e) => { if (e.key === "Enter") buscar(); });

        this.raiz.querySelector("[data-ordem]").addEventListener("change", (e) => {
            this.filtros.ordem = e.target.value;
            this.irPara(0);
        });
        this.raiz.querySelector("[data-filtro]")?.addEventListener("change", (e) => {
            this.filtros.situacao = e.target.value;
            this.irPara(0);
        });

        this.raiz.querySelectorAll(".segmentos input").forEach((r) =>
            r.addEventListener("change", () => {
                this.filtros.qtd = Number(r.value);
                this.irPara(0);
            }));

        this.btAnterior.addEventListener("click", () => this.irPara(this.pagina - 1));
        this.btProxima.addEventListener("click", () => this.irPara(this.pagina + 1));

        this.tbody.addEventListener("click", (e) => this.abrirLinha(e.target.closest("tr")));
        this.tbody.addEventListener("keydown", (e) => {
            if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                this.abrirLinha(e.target.closest("tr"));
            }
        });
    }

    /** Escolhe o filtro de situação por código (ex.: link do painel). */
    definirFiltro(valor) {
        const select = this.raiz.querySelector("[data-filtro]");
        if (!select || ![...select.options].some((o) => o.value === valor)) return;
        select.value = valor;
        this.filtros.situacao = valor;
    }

    /** Repete nas células a classe da coluna (ex.: "dir", "opcional"). */
    aplicarClassesColunas() {
        const classes = this.colunas.map((c) => (c.classe ?? "").split(" ").filter(Boolean));
        if (!classes.some((c) => c.length)) return;
        for (const tr of this.tbody.rows) {
            [...tr.cells].forEach((td, i) => classes[i]?.length && td.classList.add(...classes[i]));
        }
    }

    abrirLinha(tr) {
        const indice = tr?.dataset.indice;
        if (indice !== undefined) this.aoAbrir(this.itens[Number(indice)]);
    }

    irPara(pagina) {
        this.pagina = Math.max(0, pagina);
        this.filtros.inicio = this.pagina * this.filtros.qtd;
        return this.recarregar();
    }

    async recarregar() {
        const n = this.colunas.length;
        this.tbody.innerHTML = Array.from({ length: 4 }, () =>
            `<tr class="carregando">${"<td><span></span></td>".repeat(n)}</tr>`).join("");
        this.btAnterior.disabled = this.btProxima.disabled = true;

        const pedido = (this.ultimoPedido = {});
        const result = await post(this.endpoint, this.filtros);
        if (pedido !== this.ultimoPedido) return; // resposta de uma busca antiga

        if (!result.ok) {
            this.itens = [];
            this.tbody.innerHTML = `<tr><td colspan="${n}"><div class="estado">
                <strong>Não foi possível carregar a lista</strong><p>${esc(result.message)}</p>
                <button type="button" class="botao" data-tentar>Tentar de novo</button></div></td></tr>`;
            this.tbody.querySelector("[data-tentar]").addEventListener("click", () => this.recarregar());
            this.info.textContent = "";
            return;
        }

        this.itens = await lerJson(result, []);

        if (this.itens.length === 0) {
            const buscando = this.filtros.pesquisa !== "" || this.filtros.situacao !== "";
            const titulo = this.filtros.pesquisa
                ? `Nada encontrado para “${this.filtros.pesquisa}”`
                : buscando ? "Nada nesta situação" : this.vazio.titulo;
            this.tbody.innerHTML = `<tr><td colspan="${n}"><div class="estado">
                <strong>${esc(titulo)}</strong>
                <p>${esc(buscando ? this.vazio.busca : this.vazio.texto)}</p></div></td></tr>`;
        } else {
            this.tbody.innerHTML = this.itens.map((item, i) =>
                `<tr tabindex="0" data-indice="${i}" class="${this.classeLinha?.(item) ?? ""}">${this.linha(item)}</tr>`).join("");
            this.aplicarClassesColunas();
        }

        const de = this.filtros.inicio + (this.itens.length ? 1 : 0);
        const ate = this.filtros.inicio + this.itens.length;
        this.info.textContent = this.itens.length ? `Mostrando ${de}–${ate}` : "";
        this.btAnterior.disabled = this.pagina === 0;
        this.btProxima.disabled = this.itens.length < this.filtros.qtd;
    }
}

/* --------------------------------------------------------------------------
   Seletor com busca (combobox): digita, navega com as setas, Enter escolhe.
   Usado para escolher cliente, fornecedor e produtos em vendas e compras.
   -------------------------------------------------------------------------- */

const LIMITE_RESULTADOS = 8;

export async function buscarEm(endpoint, termo) {
    const result = await post(endpoint, { pesquisa: termo, qtd: LIMITE_RESULTADOS });
    if (!result.ok) return { erro: result.message };
    return { itens: await lerJson(result, []) };
}

export class Seletor {
    /**
     * @param {object} o
     * @param {HTMLElement} o.raiz      elemento .seletor com um <input> e uma <ul class="opcoes">
     * @param {(termo:string)=>Promise<{itens?:any[], erro?:string}>} o.buscar
     * @param {(item:any)=>string} o.renderizar   HTML da opção (já escapado)
     * @param {(item:any)=>boolean} [o.disponivel]
     * @param {(item:any)=>void} o.aoEscolher
     */
    constructor({ raiz, buscar, renderizar, disponivel = () => true, aoEscolher }) {
        this.input = raiz.querySelector("input");
        this.lista = raiz.querySelector(".opcoes");
        this.buscar = buscar;
        this.renderizar = renderizar;
        this.disponivel = disponivel;
        this.aoEscolher = aoEscolher;
        this.itens = [];
        this.ativo = -1;

        const busca = raiz.querySelector(".busca");
        if (busca && !busca.querySelector("svg")) busca.insertAdjacentHTML("afterbegin", icones.busca);

        this.pesquisarDepois = debounce(() => this.pesquisar(), 250);
        this.input.addEventListener("input", () => {
            // A lista na tela não corresponde mais ao texto digitado.
            this.desatualizado = true;
            this.pesquisarDepois();
        });
        this.input.addEventListener("focus", () => this.pesquisar());
        // Sair do campo fecha a lista, mas um Enter já dado continua valendo.
        this.input.addEventListener("blur", () => this.fechar(false));
        this.input.addEventListener("keydown", (e) => this.teclado(e));

        // mousedown evita o blur antes do clique.
        this.lista.addEventListener("mousedown", (e) => e.preventDefault());
        this.lista.addEventListener("click", (e) => {
            const li = e.target.closest("li[data-i]");
            if (li) this.escolher(Number(li.dataset.i));
        });
    }

    async pesquisar() {
        const termo = this.input.value.trim();
        const pedido = (this.ultimo = {});
        const resultado = await this.buscar(termo);
        if (pedido !== this.ultimo) return; // chegou a resposta de uma busca mais nova

        const focado = document.activeElement === this.input;
        if (!focado && !this.escolherAoChegar) return;
        // Só está em dia se o resultado corresponde ao texto atual do campo.
        this.desatualizado = termo !== this.input.value.trim();

        if (resultado.erro) {
            this.escolherAoChegar = false;
            if (focado) this.mostrar(`<li class="aviso-lista">${esc(resultado.erro)}</li>`);
            return;
        }

        this.itens = resultado.itens;
        this.ativo = this.itens.findIndex((i) => this.disponivel(i));

        // Enter dado antes da resposta: escolhe agora, mesmo que o foco já tenha saído.
        if (this.escolherAoChegar && !this.desatualizado) {
            this.escolherAoChegar = false;
            if (this.ativo >= 0) {
                this.escolher(this.ativo);
                return;
            }
        }
        if (!focado) return;

        if (this.itens.length === 0) {
            this.mostrar(`<li class="aviso-lista">${termo ? "Nada encontrado." : "Nenhum cadastro ativo."}</li>`);
            return;
        }
        this.mostrar(this.itens.map((item, i) => `
            <li role="option" id="${this.lista.id}-${i}" data-i="${i}"
                aria-selected="${i === this.ativo}"${this.disponivel(item) ? "" : ' aria-disabled="true"'}>
                ${this.renderizar(item)}
            </li>`).join(""));
        this.marcar();
    }

    mostrar(html) {
        this.lista.innerHTML = html;
        this.lista.classList.remove("oculto");
        this.input.setAttribute("aria-expanded", "true");
    }

    /** Fecha a lista. Com cancelarEscolha = false, um Enter pendente ainda é atendido. */
    fechar(cancelarEscolha = true) {
        if (cancelarEscolha) this.escolherAoChegar = false;
        this.lista.classList.add("oculto");
        this.input.setAttribute("aria-expanded", "false");
        this.input.removeAttribute("aria-activedescendant");
    }

    get aberto() {
        return !this.lista.classList.contains("oculto");
    }

    marcar() {
        this.lista.querySelectorAll("li[data-i]").forEach((li) =>
            li.setAttribute("aria-selected", String(Number(li.dataset.i) === this.ativo)));
        const atual = this.lista.querySelector(`li[data-i="${this.ativo}"]`);
        if (atual) {
            this.input.setAttribute("aria-activedescendant", atual.id);
            atual.scrollIntoView({ block: "nearest" });
        }
    }

    mover(passo) {
        if (!this.itens.length) return;
        let i = this.ativo;
        for (let n = 0; n < this.itens.length; n++) {
            i = (i + passo + this.itens.length) % this.itens.length;
            if (this.disponivel(this.itens[i])) break;
        }
        this.ativo = i;
        this.marcar();
    }

    teclado(e) {
        if (e.key === "ArrowDown") {
            e.preventDefault();
            this.aberto ? this.mover(1) : this.pesquisar();
        } else if (e.key === "ArrowUp") {
            e.preventDefault();
            this.mover(-1);
        } else if (e.key === "Enter") {
            e.preventDefault(); // não envia o formulário
            this.confirmar();
        } else if (e.key === "Escape" && this.aberto) {
            e.preventDefault(); // fecha só a lista, não a gaveta
            e.stopPropagation();
            this.fechar();
        }
    }

    /**
     * Enter: com a lista em dia, escolhe na hora. Se a lista ainda é de uma
     * busca anterior, registra a intenção e escolhe assim que chegar o
     * resultado do texto atual.
     */
    confirmar() {
        if (this.aberto && !this.desatualizado) {
            if (this.ativo >= 0) this.escolher(this.ativo);
            return;
        }
        this.escolherAoChegar = true;
        this.pesquisarDepois.cancelar();
        this.pesquisar();
    }

    escolher(i) {
        const item = this.itens[i];
        if (!item || !this.disponivel(item)) return;
        this.input.value = "";
        this.fechar();
        this.aoEscolher(item);
    }
}

/* --------------------------------------------------------------------------
   Estoque
   -------------------------------------------------------------------------- */

/** Estoque igual ou abaixo do mínimo (RF14) — mesma regra da vw_estoque. */
export function estoqueBaixo(produto) {
    return Number(produto.qtd_estoque) <= Number(produto.estoque_minimo);
}

export function medidorEstoque(produto) {
    const qtd = Number(produto.qtd_estoque) || 0;
    const min = Number(produto.estoque_minimo) || 0;
    const escala = Math.max(qtd, min * 2, 1);
    const largura = Math.min(100, (Math.max(qtd, 0) / escala) * 100);
    const marca = Math.min(100, (min / escala) * 100);
    const baixo = estoqueBaixo(produto);
    const sigla = esc(produto.unidade?.sigla ?? "");

    return `
        <div class="medidor${baixo ? " baixo" : ""}" title="Mínimo: ${quantidade(min)} ${sigla}">
            <div class="medidor-valor"><strong>${quantidade(qtd)}</strong><span class="mudo">${sigla}</span></div>
            <div class="medidor-barra" aria-hidden="true">
                <span style="width:${largura.toFixed(1)}%"></span>
                ${min > 0 ? `<i style="left:${marca.toFixed(1)}%"></i>` : ""}
            </div>
        </div>`;
}

/** Passo do campo de quantidade: unidades inteiras (UN, SC) andam de 1 em 1. */
export const passoQuantidade = (unidade) => (unidade?.inteira ? "1" : "0.001");
