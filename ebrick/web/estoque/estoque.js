import * as lib from "/lib.js";

await lib.montarLayout("estoque");

const $ = (id) => document.getElementById(id);
const campos = {
    codigo: $("codigo"),
    nome: $("nome"),
    descricao: $("descricao"),
    categoria: $("categoria"),
    unidade: $("unidade"),
    preco: $("preco"),
    minimo: $("minimo"),
    ativo: $("ativo"),
};

/* ---- Categorias e unidades ------------------------------------------- */

let categorias = [];
const unidades = await lib.post("unidades").then((r) => lib.lerJson(r, []));

async function carregarCategorias() {
    categorias = await lib.post("categorias").then((r) => lib.lerJson(r, []));
    const atual = campos.categoria.value;
    campos.categoria.innerHTML = categorias
        .map((c) => `<option value="${c.id}">${lib.esc(c.nome)}</option>`).join("");
    if (atual) campos.categoria.value = atual;
}
await carregarCategorias();

campos.unidade.innerHTML = unidades
    .map((u) => `<option value="${u.id}">${lib.esc(u.descricao)} (${lib.esc(u.sigla)})</option>`).join("");

/* ---- Listagem ---------------------------------------------------------- */

const listagem = new lib.Listagem({
    raiz: $("listagem"),
    endpoint: "buscar_produtos",
    placeholder: "Buscar por código, nome ou categoria",
    filtro: {
        nome: "Situação",
        opcoes: [
            { id: "", nome: "Todos" },
            { id: "ativos", nome: "Ativos" },
            { id: "repor", nome: "Para repor" },
            { id: "inativos", nome: "Inativos" },
        ],
    },
    ordens: [
        { id: "nome", nome: "Nome" },
        { id: "codigo", nome: "Código" },
        { id: "categoria", nome: "Categoria" },
        { id: "repor", nome: "Repor primeiro" },
        { id: "qtd", nome: "Maior estoque" },
        { id: "preco", nome: "Maior preço" },
        { id: "ativo", nome: "Ativos primeiro" },
    ],
    colunas: [
        { titulo: "Código", classe: "opcional" },
        { titulo: "Produto" },
        { titulo: "Estoque" },
        { titulo: "Preço", classe: "dir" },
        { titulo: "Situação" },
    ],
    classeLinha: (p) => (p.ativo ? "" : "inativo"),
    linha: (p) => `
        <td class="codigo">${lib.esc(p.codigo)}</td>
        <td><span class="principal">${lib.esc(p.nome)}</span><span class="secundario">${lib.esc(p.categoria.nome)}<span class="so-estreito">, ${lib.esc(p.codigo)}</span></span></td>
        <td>${lib.medidorEstoque(p)}</td>
        <td class="dir num">${lib.dinheiro(p.preco_venda)}<span class="secundario">por ${lib.esc(p.unidade.sigla)}</span></td>
        <td>${situacao(p)}</td>`,
    aoAbrir: (p) => cadastro.editar(p),
    vazio: {
        titulo: "Nenhum produto cadastrado",
        texto: lib.pode("CADASTRAR_PRODUTO") ? "Use “Novo produto” para cadastrar o primeiro." : "Os produtos cadastrados aparecem aqui.",
        busca: "Confira o código ou tente parte do nome.",
    },
});

// Link do painel inicial: /estoque/index.html#repor
if (location.hash === "#repor") listagem.definirFiltro("repor");

function situacao(p) {
    if (!p.ativo) return `<span class="selo selo-cancelada">Inativo</span>`;
    if (lib.estoqueBaixo(p)) return `<span class="selo selo-alerta">Repor</span>`;
    return `<span class="mudo">Ativo</span>`;
}

/* ---- Cadastro ---------------------------------------------------------- */

/** Número para o campo de texto, sem separador de milhar (1.000 seria lido como 1). */
const paraTexto = (n) => String(Number(n)).replace(".", ",");

const cadastro = new lib.Cadastro({
    dialog: $("gaveta-produto"),
    endpoints: { adicionar: "adicionar_produto", atualizar: "atualizar_produto", excluir: "excluir_produto" },
    permite: { editar: lib.pode("EDITAR_PRODUTO"), excluir: lib.pode("EXCLUIR_PRODUTO") },
    titulos: {
        novo: "Novo produto",
        botaoNovo: "Adicionar produto",
        editar: (p) => p.nome,
        subtituloEditar: (p) => `Código ${p.codigo}`,
    },
    textos: {
        adicionado: "Produto adicionado.",
        salvo: "Alterações salvas.",
        excluido: "Produto excluído.",
    },
    preencher(p) {
        campos.codigo.value = p?.codigo ?? "";
        campos.nome.value = p?.nome ?? "";
        campos.descricao.value = p?.descricao ?? "";
        campos.categoria.value = p?.categoria.id ?? categorias[0]?.id ?? "";
        campos.unidade.value = p?.unidade.id ?? unidades[0]?.id ?? "";
        campos.preco.value = p ? Number(p.preco_venda).toFixed(2).replace(".", ",") : "";
        campos.minimo.value = p ? paraTexto(p.estoque_minimo) : "0";
        campos.ativo.checked = p?.ativo ?? true;
        if (p) $("em-estoque").textContent = `${lib.quantidade(p.qtd_estoque)} ${p.unidade.sigla}`;
    },
    coletar() {
        const codigo = lib.obrigatorio(campos.codigo, "Informe o código do produto.");
        const nome = lib.obrigatorio(campos.nome, "Informe o nome do produto.");
        const preco = numero(campos.preco, "Informe um preço de venda igual ou maior que zero.");
        const minimo = campos.minimo.value.trim() === "" ? 0 : numero(campos.minimo, "O estoque mínimo deve ser igual ou maior que zero.");

        return {
            codigo,
            nome,
            descricao: campos.descricao.value.trim(),
            id_categoria: Number(campos.categoria.value),
            id_unidade: Number(campos.unidade.value),
            preco_venda: preco,
            estoque_minimo: minimo,
            ativo: campos.ativo.checked,
        };
    },
    aoMudar: () => listagem.recarregar(),
});

function numero(campo, mensagem) {
    const valor = lib.numero(campo.value);
    if (!Number.isFinite(valor) || valor < 0) throw new lib.ErroValidacao(mensagem, campo);
    return valor;
}

/* ---- Categorias (RF02) -------------------------------------------------- */

const podeCategorias = {
    criar: lib.pode("CADASTRAR_PRODUTO"),
    editar: lib.pode("EDITAR_PRODUTO"),
    excluir: lib.pode("EXCLUIR_PRODUTO"),
};
const dialogCategorias = $("gaveta-categorias");
const gavetaCategorias = new lib.Gaveta(dialogCategorias);
const catNome = $("categoria-nome");
const catDescricao = $("categoria-descricao");
const salvarCategoria = $("salvar-categoria");
const excluirCategoria = $("excluir-categoria");
let categoriaAtual = null;
excluirCategoria.innerHTML = `${lib.icones.lixeira}Excluir`;

function editarCategoria(c) {
    categoriaAtual = c;
    gavetaCategorias.erro("");
    catNome.value = c?.nome ?? "";
    catDescricao.value = c?.descricao ?? "";
    const pode = c ? podeCategorias.editar : podeCategorias.criar;
    dialogCategorias.querySelector("fieldset").disabled = !pode;
    $("t-categoria").textContent = c ? `Editar “${c.nome}”` : "Nova categoria";
    salvarCategoria.textContent = c ? "Salvar categoria" : "Adicionar categoria";
    salvarCategoria.classList.toggle("oculto", !pode);
    excluirCategoria.classList.toggle("oculto", !c || !podeCategorias.excluir);
    $("nova-categoria").classList.toggle("oculto", !c || !podeCategorias.criar);
    if (pode) catNome.focus();
}

async function listarCategorias() {
    const result = await lib.post("buscar_categorias");
    const lista = await lib.lerJson(result, []);
    $("lista-categorias").innerHTML = lista.map((c, i) => `
        <tr tabindex="0" data-indice="${i}">
            <td><span class="principal">${lib.esc(c.nome)}</span><span class="secundario">${lib.esc(c.descricao ?? "")}</span></td>
            <td class="dir num">${c.qtd_produtos}</td>
        </tr>`).join("");
    $("lista-categorias").onclick = (e) => {
        const tr = e.target.closest("tr[data-indice]");
        if (tr) editarCategoria(lista[Number(tr.dataset.indice)]);
    };
    $("lista-categorias").onkeydown = (e) => {
        if (e.key === "Enter") {
            e.preventDefault();
            e.target.closest("tr[data-indice]")?.click();
        }
    };
}

async function aposMudarCategoria(mensagem) {
    lib.aviso(mensagem);
    await Promise.all([listarCategorias(), carregarCategorias()]);
    editarCategoria(null);
    listagem.recarregar();
}

$("nova-categoria").addEventListener("click", () => editarCategoria(null));

dialogCategorias.querySelector("form").addEventListener("submit", async (e) => {
    e.preventDefault();
    gavetaCategorias.erro("");
    const nome = catNome.value.trim();
    if (!nome) {
        gavetaCategorias.erro("Informe o nome da categoria.");
        catNome.focus();
        return;
    }
    const editando = categoriaAtual !== null;
    gavetaCategorias.ocupado(true);
    const result = await lib.post(editando ? "atualizar_categoria" : "adicionar_categoria",
        { id: categoriaAtual?.id, nome, descricao: catDescricao.value.trim() });
    gavetaCategorias.ocupado(false);
    if (!result.ok) {
        gavetaCategorias.erro(result.message);
        return;
    }
    aposMudarCategoria(editando ? "Categoria salva." : "Categoria adicionada.");
});

lib.botaoConfirmacao(excluirCategoria, "Confirmar exclusão", async () => {
    gavetaCategorias.ocupado(true);
    const result = await lib.post("excluir_categoria", { id: categoriaAtual.id });
    gavetaCategorias.ocupado(false);
    if (!result.ok) {
        gavetaCategorias.erro(result.message);
        return;
    }
    aposMudarCategoria("Categoria excluída.");
});

if (podeCategorias.criar || podeCategorias.editar || podeCategorias.excluir) {
    $("abrir-categorias").classList.remove("oculto");
    $("abrir-categorias").addEventListener("click", async () => {
        editarCategoria(null);
        gavetaCategorias.abrir();
        await listarCategorias();
        if (podeCategorias.criar) catNome.focus();
    });
}

/* ---- Botões ------------------------------------------------------------ */

if (lib.pode("CADASTRAR_PRODUTO")) {
    $("novo").innerHTML = `${lib.icones.mais}Novo produto`;
    $("novo").classList.remove("oculto");
    $("novo").addEventListener("click", () => cadastro.novo());
}

listagem.recarregar();
