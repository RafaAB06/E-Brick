package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.auth.Sessoes;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.entities.usuarios.UsuarioRepository;
import br.edu.unoesc.ebrick.http.Cookies;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Aba Usuários (RF05, RF06).
 * GERENCIAR_USUARIOS: criar, renomear, trocar senha e excluir.
 * GERENCIAR_PERMISSOES: escolher as permissões de cada usuário.
 */
public final class UsuariosHandler extends HandlerAba {
	private final UsuarioRepository usuarios = UsuarioRepository.getInstancia();

	public UsuariosHandler() {
		super(Aba.USUARIOS);

		rota("buscar_usuarios", null, r -> Json.objeto()
				.com("usuarios", usuarios.listar())
				.com("permissoes", Permissoes.todas())
				.fim());
		rota("adicionar_usuario", Permissoes.GERENCIAR_USUARIOS, this::adicionar);
		rota("atualizar_usuario", null, this::atualizar);
		rota("excluir_usuario", Permissoes.GERENCIAR_USUARIOS, this::excluir);
	}

	private Object adicionar(Requisicao r) throws SQLException {
		Dados d = r.dados();
		Set<String> permissoes = r.usuario().temPermissao(Permissoes.GERENCIAR_PERMISSOES)
				? new LinkedHashSet<>(d.textos("permissoes"))
				: Set.of();
		long id = usuarios.criar(d.texto("login"), d.texto("senha"), permissoes);
		return Json.objeto().com("id", id).fim();
	}

	/** Cada parte só é alterada por quem tem a permissão correspondente. */
	private Object atualizar(Requisicao r) throws SQLException {
		Dados d = r.dados();
		Usuario atual = r.usuario();
		long id = d.id("id", "Usuário inválido.");
		boolean proprio = id == atual.getId();

		boolean podeUsuarios = atual.temPermissao(Permissoes.GERENCIAR_USUARIOS);
		boolean podePermissoes = atual.temPermissao(Permissoes.GERENCIAR_PERMISSOES);

		String login = podeUsuarios ? d.texto("login") : null;
		String senha = podeUsuarios && !d.texto("senha").isEmpty() ? d.texto("senha") : null;

		List<String> permissoes = null;
		if (podePermissoes && d.tem("permissoes")) {
			permissoes = d.textos("permissoes");
			if (proprio && !new LinkedHashSet<>(permissoes).equals(atual.getPermissoes())) {
				throw ErroRequisicao.invalido("Você não pode alterar as próprias permissões. Peça a outro administrador.");
			}
			if (proprio) permissoes = null;
		}
		if (proprio && login != null && !login.equals(atual.getLogin())) {
			throw ErroRequisicao.invalido("Para trocar o próprio login, peça a outro administrador.");
		}

		usuarios.atualizar(id, login, senha, permissoes);

		// Permissões ou senha mudaram: as sessões abertas desse usuário caem.
		if (!proprio && (permissoes != null || senha != null || login != null)) {
			Sessoes.getInstancia().invalidarUsuario(id, null);
		} else if (proprio && senha != null) {
			Sessoes.getInstancia().invalidarUsuario(id, Cookies.getCookieSessao(r.exchange()));
		}
		return null;
	}

	private Object excluir(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Usuário inválido.");
		if (id == r.usuario().getId()) throw ErroRequisicao.invalido("Você não pode excluir o próprio usuário.");

		usuarios.excluir(id);
		Sessoes.getInstancia().invalidarUsuario(id, null);
		return null;
	}
}
