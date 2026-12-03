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
 * Handler da página inicial e do resumo do painel em {@code POST /inicio/resumo}.
 */
public class InicioHandler extends HandlerAutenticado {

	/**
	 * Cria o handler para a rota {@code /inicio}.
	 */
	public InicioHandler() {
		super("/inicio");
	}

	/**
	 * Retorna o resumo em {@code POST /inicio/resumo} ou delega ao {@link HandlerAutenticado}.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param usuario usuário autenticado
	 * @throws Exception se ocorrer erro de banco ou de envio da resposta
	 */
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

	/**
	 * Redireciona {@code GET} sem página específica para {@link HttpUtils#PAGINA_INICIO}.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws java.io.IOException se falhar ao alterar o cabeçalho de localização
	 */
	@Override
	protected void handleGetSemPagina(HttpExchange exchange) throws java.io.IOException {
		HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_INICIO);
	}

	/**
	 * Retorna em {@code GET /sessao} os dados do usuário, abas permitidas e permissões.
	 */
	public static class SessaoHandler extends HandlerAutenticado {

		/**
		 * Cria o handler para a rota {@code /sessao}.
		 */
		public SessaoHandler() {
			super("/sessao");
		}

		/**
		 * Responde com os dados da sessão em {@code GET} ou retorna método inválido.
		 *
		 * @param exchange troca HTTP da requisição
		 * @param usuario usuário autenticado
		 * @throws Exception se falhar ao montar ou enviar a resposta JSON
		 */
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