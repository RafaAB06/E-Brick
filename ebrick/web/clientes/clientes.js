import * as lib from "/lib.js";

await lib.montarLayout("clientes");

const $ = (id) => document.getElementById(id);
const campos = {
    nome: $("nome"),
    documento: $("documento"),
    telefone: $("telefone"),
    email: $("email"),
    endereco: $("endereco"),
    cidade: $("cidade"),
    estado: $("estado"),
    ativo: $("ativo"),
};
const tipos = document.querySelectorAll('input[name="tipo"]');

campos.estado.innerHTML = `<option value="">Selecione</option>` +
    lib.UFS.map((uf) => `<option>${uf}</option>`).join("");

/* ---- Tipo de pessoa e máscaras ---------------------------------------- */

let tipoAtual = "PF";
const mascaraTelefone = lib.aplicarMascara(campos.telefone, "telefone");
const mascaraDocumento = lib.aplicarMascara(campos.documento, () => (tipoAtual === "PF" ? "cpf" : "cnpj"));

function definirTipo(tipo) {
    tipoAtual = tipo;
    tipos.forEach((r) => { r.checked = r.value === tipo; });
    $("rotulo-documento").textContent = tipo === "PF" ? "CPF" : "CNPJ";
    $("rotulo-nome").textContent = tipo === "PF" ? "Nome completo" : "Razão social";
}

tipos.forEach((r) => r.addEventListener("change", () => {
    definirTipo(r.value);
    campos.documento.value = "";
}));

/* ---- Listagem ---------------------------------------------------------- */

const listagem = new lib.Listagem({
    raiz: $("listagem"),
    endpoint: "buscar_clientes",
    placeholder: "Buscar por nome, CPF, CNPJ, cidade ou UF",
    ordens: [
        { id: "nome", nome: "Nome" },
        { id: "cidade", nome: "Cidade" },
        { id: "estado", nome: "Estado" },
        { id: "pf", nome: "Pessoas físicas primeiro" },
        { id: "pj", nome: "Pessoas jurídicas primeiro" },
        { id: "ativo", nome: "Ativos primeiro" },
    ],
    colunas: [
        { titulo: "Cliente" },
        { titulo: "CPF / CNPJ" },
        { titulo: "Telefone", classe: "opcional" },
        { titulo: "Cidade", classe: "opcional" },
        { titulo: "Situação" },
    ],
    classeLinha: (c) => (c.ativo ? "" : "inativo"),
    linha: (c) => `
        <td><span class="principal">${lib.esc(c.nome)}</span><span class="secundario">${lib.esc(c.email ?? "")}</span></td>
        <td class="codigo">${lib.esc(lib.documento(c).valor)}</td>
        <td class="num">${lib.esc(c.telefone ?? "")}</td>
        <td>${lib.esc(c.cidade ?? "")}${c.estado ? `<span class="secundario">${lib.esc(c.estado)}</span>` : ""}</td>
        <td>${c.ativo ? `<span class="mudo">Ativo</span>` : `<span class="selo selo-cancelada">Inativo</span>`}</td>`,
    aoAbrir: (c) => cadastro.editar(c),
    vazio: {
        titulo: "Nenhum cliente cadastrado",
        texto: lib.pode("CADASTRAR_CLIENTE") ? "Use “Novo cliente” para cadastrar o primeiro." : "Os clientes cadastrados aparecem aqui.",
        busca: "Tente parte do nome ou só os números do documento.",
    },
});

/* ---- Cadastro ---------------------------------------------------------- */

const cadastro = new lib.Cadastro({
    dialog: $("gaveta-cliente"),
    endpoints: { adicionar: "adicionar_cliente", atualizar: "atualizar_cliente", excluir: "excluir_cliente" },
    permite: { editar: lib.pode("EDITAR_CLIENTE"), excluir: lib.pode("EDITAR_CLIENTE") },
    titulos: {
        novo: "Novo cliente",
        botaoNovo: "Adicionar cliente",
        editar: (c) => c.nome,
        subtituloEditar: (c) => {
            const d = lib.documento(c);
            return `${c.tipo_pessoa === "PJ" ? "Pessoa jurídica" : "Pessoa física"}, ${d.tipo} ${d.valor}`;
        },
    },
    textos: {
        adicionado: "Cliente adicionado.",
        salvo: "Alterações salvas.",
        excluido: "Cliente excluído.",
    },
    preencher(c) {
        // O tipo (física/jurídica) não muda depois do cadastro.
        definirTipo(c?.tipo_pessoa ?? "PF");
        campos.nome.value = c?.nome ?? "";
        campos.documento.value = c?.documento ?? "";
        mascaraDocumento();
        campos.telefone.value = c?.telefone ?? "";
        mascaraTelefone();
        campos.email.value = c?.email ?? "";
        campos.endereco.value = c?.endereco ?? "";
        campos.cidade.value = c?.cidade ?? "";
        campos.estado.value = c?.estado ?? "";
        campos.ativo.checked = c?.ativo ?? true;
    },
    coletar() {
        const pf = tipoAtual === "PF";
        const nome = lib.obrigatorio(campos.nome, pf ? "Informe o nome do cliente." : "Informe a razão social.");

        const doc = lib.digitos(campos.documento.value);
        const tamanho = pf ? 11 : 14;
        if (doc.length !== tamanho) {
            throw new lib.ErroValidacao(`O ${pf ? "CPF" : "CNPJ"} precisa ter ${tamanho} dígitos.`, campos.documento);
        }

        const telefone = lib.digitos(campos.telefone.value);
        if (telefone && (telefone.length < 10 || telefone.length > 11)) {
            throw new lib.ErroValidacao("Informe o telefone com DDD (10 ou 11 dígitos).", campos.telefone);
        }

        const email = campos.email.value.trim();
        if (email && !campos.email.checkValidity()) {
            throw new lib.ErroValidacao("Confira o e-mail: ele parece incompleto.", campos.email);
        }

        return {
            tipo_pessoa: tipoAtual,
            nome,
            documento: doc,
            telefone,
            email,
            endereco: campos.endereco.value.trim(),
            cidade: campos.cidade.value.trim(),
            estado: campos.estado.value,
            ativo: campos.ativo.checked,
        };
    },
    aoMudar: () => listagem.recarregar(),
});

/* ---- Botões ------------------------------------------------------------ */

if (lib.pode("CADASTRAR_CLIENTE")) {
    $("novo").innerHTML = `${lib.icones.mais}Novo cliente`;
    $("novo").classList.remove("oculto");
    $("novo").addEventListener("click", () => cadastro.novo());
}

listagem.recarregar();
