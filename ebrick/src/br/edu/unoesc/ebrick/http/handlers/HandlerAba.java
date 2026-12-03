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
 * Handler base para abas do sistema, servindo páginas via {@code GET} e executando ações via {@code POST}.
 */
public abstract class HandlerAba extends HandlerAutenticado {

	/**
	 * Ação executada por uma rota {@code POST} da aba.
	 */
	@FunctionalInterface
	public interface Acao {

		/**
		 * Executa a ação com os dados da requisição.
		 *
		 * @param requisicao requisição com contexto HTTP, usuário e dados JSON
		 * @return {@code JSONObject}, {@code JSONArray}, {@code String}, {@link Resposta} ou {@code null} para resposta padrão
		 * @throws SQLException se ocorrer erro de banco de dados
		 */
		Object executar(Requisicao requisicao) throws SQLException;
	}

	private record Rota(String permissao, Acao acao) {}

	private final Aba aba;
	private final Map<String, Rota> rotas = new HashMap<>();

	/**
	 * Cria o handler associado à {@link Aba} informada.
	 *
	 * @param aba aba do sistema representada pelo handler
	 */
	protected HandlerAba(Aba aba) {
		super(aba.getCaminho());
		this.aba = aba;
	}

	/**
	 * Retorna a aba associada ao handler.
	 *
	 * @return aba do sistema
	 */
	public Aba getAba() {
		return aba;
	}

	/**
	 * Registra uma ação {@code POST} na rota {@code <caminhoDaAba>/<nome>}.
	 *
	 * @param nome identificador final da rota
	 * @param permissao permissão exigida além do acesso à aba, ou {@code null}
	 * @param acao função executada ao chamar a rota
	 */
	protected final void rota(String nome, String permissao, Acao acao) {
		rotas.put(nome, new Rota(permissao, acao));
	}

	/**
	 * Valida o acesso à aba e despacha {@code POST} para ações ou {@code GET} para páginas.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param usuario usuário autenticado
	 * @throws Exception se falhar na verificação, execução ou resposta
	 */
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

	/**
	 * Redireciona {@code GET} sem arquivo correspondente para {@code index.html} da aba.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws java.io.IOException se falhar ao redirecionar
	 */
	@Override
	protected void handleGetSemPagina(HttpExchange exchange) throws java.io.IOException {
		HttpUtils.mudarLocation(exchange, getRequestURI() + "/index.html");
	}

	/**
	 * Localiza a rota, confere a permissão da ação, lê o JSON do corpo e envia o resultado.
	 *
	 * @param exchange troca HTTP da requisição {@code POST}
	 * @param usuario usuário autenticado
	 * @throws Exception se ocorrer erro de validação, banco ou envio da resposta
	 */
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

	/**
	 * Lê e converte o corpo da requisição em {@link Dados} JSON.
	 *
	 * @param exchange troca HTTP da requisição
	 * @return objeto {@link Dados} preenchido
	 * @throws java.io.IOException se falhar ao ler o corpo
	 * @throws ErroRequisicao se o corpo não for um JSON válido
	 */
	private static Dados lerCorpo(HttpExchange exchange) throws java.io.IOException {
		String corpo = HttpUtils.getBody(exchange).trim();
		if (corpo.isEmpty()) return new Dados(new JSONObject());
		try {
			return new Dados(new JSONObject(corpo));
		} catch (JSONException e) {
			throw ErroRequisicao.invalido("Os dados enviados não estão em um formato válido.");
		}
	}

	/**
	 * Serializa e envia o retorno da ação conforme seu tipo.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param resultado objeto retornado pela {@link Acao}
	 * @throws java.io.IOException se falhar ao enviar a resposta
	 */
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

	/**
	 * Parâmetros padrão de paginação e busca enviados pelo cliente.
	 *
	 * @param pesquisa termo de busca
	 * @param ordem critério de ordenação
	 * @param inicio índice inicial não negativo
	 * @param qtd quantidade de registros por página
	 */
	protected record Pagina(String pesquisa, String ordem, int inicio, int qtd) {

		/**
		 * Extrai os parâmetros de paginação a partir de {@link Dados}.
		 *
		 * @param dados dados de entrada da requisição
		 * @return instância de {@link Pagina} com valores normalizados
		 */
		public static Pagina de(Dados dados) {
			return new Pagina(
					dados.texto("pesquisa"),
					dados.texto("ordem"),
					Math.max(0, dados.inteiro("inicio", 0)),
					dados.inteiro("qtd", 25));
		}
	}
}