import * as lib from "/lib.js";

const sessao = await lib.montarLayout("usuarios");

const $ = (id) => document.getElementById(id);
const tbody = $("usuarios");
const campos = { login: $("login"), senha: $("senha") };
const podeUsuarios = lib.pode("GERENCIAR_USUARIOS");
const podePermissoes = lib.pode("GERENCIAR_PERMISSOES");

/** Permissões agrupadas pelo módulo onde são usadas. */
const GRUPOS = [
    { nome: "Estoque", ids: ["CONSULTAR_ESTOQUE", "CADASTRAR_PRODUTO", "EDITAR_PRODUTO", "EXCLUIR_PRODUTO", "ALTERAR_ESTOQUE"] },
    { nome: "Compras", ids: ["REALIZAR_COMPRA"] },
    { nome: "Vendas", ids: ["REALIZAR_VENDA"] },
    { nome: "Clientes", ids: ["CADASTRAR_CLIENTE", "EDITAR_CLIENTE"] },
    { nome: "Fornecedores", ids: ["CADASTRAR_FORNECEDOR", "EDITAR_FORNECEDOR"] },
    { nome: "Administração", ids: ["GERENCIAR_USUARIOS", "GERENCIAR_PERMISSOES", "GERAR_RELATORIO"] },
];

/** Módulos que cada usuário enxerga (mesma regra da classe Aba no servidor). */
const MODULOS = [
    { nome: "Estoque", ids: GRUPOS[0].ids },
    { nome: "Compras", ids: ["REALIZAR_COMPRA"] },
    { nome: "Vendas", ids: ["REALIZAR_VENDA"] },
    { nome: "Clientes", ids: GRUPOS[3].ids },
    { nome: "Fornecedores", ids: GRUPOS[4].ids },
    { nome: "Usuários", ids: ["GERENCIAR_USUARIOS", "GERENCIAR_PERMISSOES"] },
];

let usuarios = [];
let permissoes = [];

/* ---- Tabela ------------------------------------------------------------ */

async function carregar() {
    const result = await lib.post("buscar_usuarios");
    if (!result.ok) {
        tbody.innerHTML = `<tr><td colspan="3"><div class="estado"><strong>Não foi possível carregar os usuários</strong>
            <p>${lib.esc(result.message)}</p></div></td></tr>`;
        return;
    }
    ({ usuarios, permissoes } = await lib.lerJson(result, { usuarios: [], permissoes: [] }));
    montarPermissoes();

    tbody.innerHTML = usuarios.map((u, i) => {
        const modulos = MODULOS.filter((m) => m.ids.some((id) => u.permissoes.includes(id)));
        return `
            <tr tabindex="0" data-indice="${i}" class="${u.permissoes.length ? "" : "inativo"}">
                <td><span class="principal">${lib.esc(u.login)}</span>${u.id === sessao.id ? `<span class="secundario">Você</span>` : ""}</td>
                <td>${modulos.length
                    ? `<div class="modulos-usuario">${modulos.map((m) => `<span class="selo">${m.nome}</span>`).join("")}</div>`
                    : `<span class="selo selo-cancelada">Sem acesso</span>`}</td>
                <td class="dir num">${u.permissoes.length}</td>
            </tr>`;
    }).join("");
}

function abrirLinha(tr) {
    const i = tr?.dataset.indice;
    if (i !== undefined) cadastro.editar(usuarios[Number(i)]);
}
tbody.addEventListener("click", (e) => abrirLinha(e.target.closest("tr")));
tbody.addEventListener("keydown", (e) => {
    if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        abrirLinha(e.target.closest("tr"));
    }
});

/* ---- Caixas de permissão ---------------------------------------------- */

function montarPermissoes() {
    const conhecidas = new Set(GRUPOS.flatMap((g) => g.ids));
    const outras = permissoes.filter((p) => !conhecidas.has(p.id)).map((p) => p.id);
    const grupos = outras.length ? [...GRUPOS, { nome: "Outras", ids: outras }] : GRUPOS;
    const porId = new Map(permissoes.map((p) => [p.id, p]));

    $("permissoes").innerHTML = grupos.map((g) => {
        const itens = g.ids.filter((id) => porId.has(id));
        if (!itens.length) return "";
        return `
            <fieldset class="grupo-permissao">
                <legend>${lib.esc(g.nome)}</legend>
                ${itens.map((id) => `
                    <label><input type="checkbox" name="permissao" value="${lib.esc(id)}">
                        <span>${lib.esc(porId.get(id).nome)}</span><small class="codigo">${lib.esc(id)}</small></label>`).join("")}
            </fieldset>`;
    }).join("");
}

const caixas = () => [...document.querySelectorAll('input[name="permissao"]')];

/* ---- Cadastro ---------------------------------------------------------- */

const cadastro = new lib.Cadastro({
    dialog: $("gaveta-usuario"),
    endpoints: { adicionar: "adicionar_usuario", atualizar: "atualizar_usuario", excluir: "excluir_usuario" },
    permite: { editar: podeUsuarios || podePermissoes, excluir: podeUsuarios },
    titulos: {
        novo: "Novo usuário",
        botaoNovo: "Adicionar usuário",
        editar: (u) => u.login,
        subtituloEditar: (u) => (u.id === sessao.id ? "Seu usuário" : `${u.permissoes.length} permissões`),
    },
    textos: {
        adicionado: "Usuário adicionado.",
        salvo: "Alterações salvas. Se o usuário estava conectado, ele precisa entrar de novo.",
        excluido: "Usuário excluído.",
    },
    preencher(u) {
        const proprio = u?.id === sessao.id;
        campos.login.value = u?.login ?? "";
        campos.senha.value = "";
        $("rotulo-senha").textContent = u ? "Nova senha" : "Senha";
        $("ajuda-senha").textContent = u ? "Deixe em branco para manter a senha atual." : "Pelo menos 6 caracteres.";
        caixas().forEach((c) => { c.checked = u ? u.permissoes.includes(c.value) : false; });

        campos.login.disabled = !podeUsuarios || proprio;
        campos.senha.disabled = !podeUsuarios;
        caixas().forEach((c) => { c.disabled = !podePermissoes || proprio; });

        const nota = $("nota-permissoes");
        nota.textContent = proprio
            ? "Você não pode alterar as próprias permissões nem excluir o próprio usuário. Peça a outro administrador."
            : !podePermissoes ? "Seu usuário não pode alterar permissões." : "";
        nota.classList.toggle("oculto", !nota.textContent);
        if (proprio) this.excluir?.classList.add("oculto");
    },
    coletar(u) {
        const dados = {};
        if (podeUsuarios) {
            const login = campos.login.value.trim();
            if (!/^[A-Za-z0-9._-]{3,64}$/.test(login)) {
                throw new lib.ErroValidacao("O login deve ter de 3 a 64 caracteres: letras sem acento, números, ponto, hífen ou sublinhado.", campos.login);
            }
            const senha = campos.senha.value;
            if ((!u || senha) && senha.length < 6) {
                throw new lib.ErroValidacao("A senha deve ter pelo menos 6 caracteres.", campos.senha);
            }
            dados.login = login;
            dados.senha = senha;
        }
        if (podePermissoes && u?.id !== sessao.id) {
            dados.permissoes = caixas().filter((c) => c.checked).map((c) => c.value);
        }
        return dados;
    },
    aoMudar: () => carregar(),
});

if (podeUsuarios) {
    $("novo").innerHTML = `${lib.icones.mais}Novo usuário`;
    $("novo").classList.remove("oculto");
    $("novo").addEventListener("click", () => cadastro.novo());
}

carregar();
