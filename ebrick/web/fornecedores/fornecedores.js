import * as lib from "/lib.js";

await lib.montarLayout("fornecedores");

const $ = (id) => document.getElementById(id);
const campos = {
    razao: $("razao"),
    fantasia: $("fantasia"),
    cnpj: $("cnpj"),
    telefone: $("telefone"),
    email: $("email"),
    endereco: $("endereco"),
    cidade: $("cidade"),
    estado: $("estado"),
    ativo: $("ativo"),
};

campos.estado.innerHTML = `<option value="">Selecione</option>` +
    lib.UFS.map((uf) => `<option>${uf}</option>`).join("");

const mascaraCNPJ = lib.aplicarMascara(campos.cnpj, "cnpj");
const mascaraTelefone = lib.aplicarMascara(campos.telefone, "telefone");

/* ---- Listagem ---------------------------------------------------------- */

const listagem = new lib.Listagem({
    raiz: $("listagem"),
    endpoint: "buscar_fornecedores",
    placeholder: "Buscar por nome, CNPJ, cidade ou UF",
    ordens: [
        { id: "nome", nome: "Razão social" },
        { id: "cidade", nome: "Cidade" },
        { id: "estado", nome: "Estado" },
        { id: "cnpj", nome: "CNPJ" },
        { id: "ativo", nome: "Ativos primeiro" },
    ],
    colunas: [
        { titulo: "Fornecedor" },
        { titulo: "CNPJ", classe: "opcional" },
        { titulo: "Telefone", classe: "opcional" },
        { titulo: "Cidade" },
        { titulo: "Situação" },
    ],
    classeLinha: (f) => (f.ativo ? "" : "inativo"),
    linha: (f) => `
        <td><span class="principal">${lib.esc(f.razao_social)}</span><span class="secundario">${lib.esc(f.nome_fantasia ?? f.email ?? "")}</span></td>
        <td class="codigo">${lib.esc(f.cnpj ?? "")}</td>
        <td class="num">${lib.esc(f.telefone ?? "")}</td>
        <td>${lib.esc(f.cidade ?? "")}${f.estado ? `<span class="secundario">${lib.esc(f.estado)}</span>` : ""}</td>
        <td>${f.ativo ? `<span class="mudo">Ativo</span>` : `<span class="selo selo-cancelada">Inativo</span>`}</td>`,
    aoAbrir: (f) => cadastro.editar(f),
    vazio: {
        titulo: "Nenhum fornecedor cadastrado",
        texto: lib.pode("CADASTRAR_FORNECEDOR") ? "Use “Novo fornecedor” para cadastrar o primeiro." : "Os fornecedores cadastrados aparecem aqui.",
        busca: "Tente parte do nome ou só os números do CNPJ.",
    },
});

/* ---- Cadastro ---------------------------------------------------------- */

const cadastro = new lib.Cadastro({
    dialog: $("gaveta-fornecedor"),
    endpoints: { adicionar: "adicionar_fornecedor", atualizar: "atualizar_fornecedor", excluir: "excluir_fornecedor" },
    permite: { editar: lib.pode("EDITAR_FORNECEDOR"), excluir: lib.pode("EDITAR_FORNECEDOR") },
    titulos: {
        novo: "Novo fornecedor",
        botaoNovo: "Adicionar fornecedor",
        editar: (f) => f.razao_social,
        subtituloEditar: (f) => [f.nome_fantasia, f.cnpj && `CNPJ ${f.cnpj}`].filter(Boolean).join(" · "),
    },
    textos: {
        adicionado: "Fornecedor adicionado.",
        salvo: "Alterações salvas.",
        excluido: "Fornecedor excluído.",
    },
    preencher(f) {
        campos.razao.value = f?.razao_social ?? "";
        campos.fantasia.value = f?.nome_fantasia ?? "";
        campos.cnpj.value = f?.cnpj ?? "";
        mascaraCNPJ();
        campos.telefone.value = f?.telefone ?? "";
        mascaraTelefone();
        campos.email.value = f?.email ?? "";
        campos.endereco.value = f?.endereco ?? "";
        campos.cidade.value = f?.cidade ?? "";
        campos.estado.value = f?.estado ?? "";
        campos.ativo.checked = f?.ativo ?? true;
    },
    coletar() {
        const razao = lib.obrigatorio(campos.razao, "Informe a razão social do fornecedor.");

        const cnpj = lib.digitos(campos.cnpj.value);
        if (cnpj && cnpj.length !== 14) throw new lib.ErroValidacao("O CNPJ precisa ter 14 dígitos (ou deixe em branco).", campos.cnpj);

        const telefone = lib.digitos(campos.telefone.value);
        if (telefone && (telefone.length < 10 || telefone.length > 11)) {
            throw new lib.ErroValidacao("Informe o telefone com DDD (10 ou 11 dígitos).", campos.telefone);
        }

        const email = campos.email.value.trim();
        if (email && !campos.email.checkValidity()) {
            throw new lib.ErroValidacao("Confira o e-mail: ele parece incompleto.", campos.email);
        }

        return {
            razao_social: razao,
            nome_fantasia: campos.fantasia.value.trim(),
            cnpj,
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

if (lib.pode("CADASTRAR_FORNECEDOR")) {
    $("novo").innerHTML = `${lib.icones.mais}Novo fornecedor`;
    $("novo").classList.remove("oculto");
    $("novo").addEventListener("click", () => cadastro.novo());
}

listagem.recarregar();
