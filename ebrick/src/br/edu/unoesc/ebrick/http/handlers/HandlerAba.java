package br.edu.unoesc.ebrick.http.handlers;

import java.net.HttpURLConnection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Requisicao;
import br.edu.unoesc.ebrick.http.Resposta;
import br.edu.unoesc.ebrick.sql.SqlErrors;

/**
 * Handler de uma aba do sistema (Estoque, Compras, Vendas...).
 *
 * GET serve as páginas da aba. POST chama uma ação registrada com
 * {@link #rota(String, String, Acao)}: o último trecho do caminho escolhe a
 * ação (ex.: POST /compras/receber_compra) e o corpo é JSON.
 *
 * Duas checagens de acesso: a aba (qualquer permissão da {@link Aba}) e a
 * ação (permissão específica, quando informada).
 */
public abstract class HandlerAba extends HandlerAutenticado {
	@FunctionalInterface
	public interface Acao {
		/**
		 * @return JSONObject/JSONArray (enviado como JSON), String (texto),
		 *         Resposta, ou null (resposta padrão "Sucesso").
		 */
		Object executar(Requisicao requisicao) throws SQLException;
	}

	private record Rota(String permissao, Acao acao) {}

	private final Aba aba;
	private final Map<String, Rota> rotas = new HashMap<>();

	protected HandlerAba(Aba aba) {
		super(aba.getCaminho());
		this.aba = aba;
	}

	public Aba getAba() {
		return aba;
	}

	/**
	 * Registra uma ação da aba.
	 * @param permissao permissão exigida além do acesso à aba (null = só a aba)
	 */
	protected final void rota(String nome, String permissao, Acao acao) {
		rotas.put(nome, new Rota(permissao, acao));
	}

	@Override
	protected void tratarAutenticado(HttpExchange exchange, Usuario usuario) throws Exception {
		if (!usuario.podeAcessar(aba)) {
			if (HttpUtils.isGet(exchange)) {
				HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_INICIO);
			} else {
				HttpUtils.send(exchange, Resposta.SEM_PERMISSAO);
			}
			return;
		}

		if (HttpUtils.isPost(exchange)) {
			executarAcao(exchange, usuario);
		} else {
			super.tratarAutenticado(exchange, usuario);
		}
	}

	@Override
	protected void handleGetSemPagina(HttpExchange exchange) throws java.io.IOException {
		HttpUtils.mudarLocation(exchange, getRequestURI() + "/index.html");
	}

	private void executarAcao(HttpExchange exchange, Usuario usuario) throws Exception {
		String caminho = exchange.getRequestURI().getPath();
		String nome = caminho.substring(caminho.lastIndexOf('/') + 1);

		Rota rota = rotas.get(nome);
		if (rota == null || !caminho.equals(getRequestURI() + "/" + nome)) {
			HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
			return;
		}
		if (rota.permissao() != null && !usuario.temPermissao(rota.permissao())) {
			HttpUtils.send(exchange, Resposta.SEM_PERMISSAO);
			return;
		}

		Dados dados = lerCorpo(exchange);
		Object resultado;
		try {
			resultado = rota.acao().executar(new Requisicao(exchange, usuario, dados));
		} catch (SQLException e) {
			throw SqlErrors.traduzir(e);
		}
		responder(exchange, resultado);
	}

	private static Dados lerCorpo(HttpExchange exchange) throws java.io.IOException {
		String corpo = HttpUtils.getBody(exchange).trim();
		if (corpo.isEmpty()) return new Dados(new JSONObject());
		try {
			return new Dados(new JSONObject(corpo));
		} catch (JSONException e) {
			throw ErroRequisicao.invalido("Os dados enviados não estão em um formato válido.");
		}
	}

	private static void responder(HttpExchange exchange, Object resultado) throws java.io.IOException {
		if (resultado == null) {
			HttpUtils.send(exchange, Resposta.PADRAO);
		} else if (resultado instanceof JSONObject objeto) {
			HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, objeto);
		} else if (resultado instanceof JSONArray array) {
			HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, array);
		} else if (resultado instanceof Resposta resposta) {
			HttpUtils.send(exchange, resposta);
		} else {
			HttpUtils.send(exchange, new Resposta(HttpURLConnection.HTTP_OK, resultado.toString()));
		}
	}

	/* ---- utilitários para as ações ---- */

	/** Lê os parâmetros de listagem enviados pelo lib.js (pesquisa, ordem, inicio, qtd). */
	protected record Pagina(String pesquisa, String ordem, int inicio, int qtd) {
		public static Pagina de(Dados dados) {
			return new Pagina(
					dados.texto("pesquisa"),
					dados.texto("ordem"),
					Math.max(0, dados.inteiro("inicio", 0)),
					dados.inteiro("qtd", 25));
		}
	}
}
