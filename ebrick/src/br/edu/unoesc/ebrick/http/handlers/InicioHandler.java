package br.edu.unoesc.ebrick.http.handlers;

import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.entities.painel.PainelRepository;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Resposta;
import br.edu.unoesc.ebrick.sql.SqlErrors;

/**
 * Página inicial (qualquer usuário logado).
 * POST /inicio/resumo devolve os números do painel.
 */
public class InicioHandler extends HandlerAutenticado {
	public InicioHandler() {
		super("/inicio");
	}

	@Override
	protected void tratarAutenticado(HttpExchange exchange, Usuario usuario) throws Exception {
		if (HttpUtils.isPost(exchange) && exchange.getRequestURI().getPath().equals("/inicio/resumo")) {
			try {
				HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, PainelRepository.getInstancia().resumo(usuario));
			} catch (java.sql.SQLException e) {
				throw SqlErrors.traduzir(e);
			}
		} else if (HttpUtils.isPost(exchange)) {
			HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
		} else {
			super.tratarAutenticado(exchange, usuario);
		}
	}

	@Override
	protected void handleGetSemPagina(HttpExchange exchange) throws java.io.IOException {
		HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_INICIO);
	}

	/**
	 * GET /sessao: quem está logado, as abas que pode abrir e os códigos de
	 * permissão (a tela esconde botões de ações não permitidas; o servidor
	 * confere de novo em cada ação).
	 */
	public static class SessaoHandler extends HandlerAutenticado {
		public SessaoHandler() {
			super("/sessao");
		}

		@Override
		protected void tratarAutenticado(HttpExchange exchange, Usuario usuario) throws Exception {
			if (!HttpUtils.isGet(exchange)) {
				HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
				return;
			}
			List<JSONObject> abas = new ArrayList<>();
			for (Aba aba : Aba.values()) {
				if (usuario.podeAcessar(aba)) abas.add(aba.toJsonObject());
			}
			HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, Json.objeto()
					.com("id", usuario.getId())
					.com("login", usuario.getLogin())
					.com("abas", abas)
					.com("permissoes", usuario.getPermissoes())
					.fim());
		}
	}
}
