package br.edu.unoesc.ebrick.http.handlers;

import java.net.HttpURLConnection;

import org.json.JSONException;
import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.AuthUtils;
import br.edu.unoesc.ebrick.auth.Sessoes;
import br.edu.unoesc.ebrick.auth.Usuarios;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.Cookies;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;
import br.edu.unoesc.ebrick.sql.SqlErrors;

/**
 * Handler HTTP responsável por gerenciar o fluxo de autenticação de usuários.
 * <p>
 * Aceita credenciais via {@code POST} em formato JSON, valida os dados no banco,
 * cria uma nova sessão com cookie seguro e, em requisições {@code GET} de usuários
 * já autenticados, redireciona para a página inicial. Outros métodos ou estados
 * são encaminhados para {@link HandlerBasico}.
 * </p>
 */
public class LoginHandler extends HandlerBasico {

	/**
	 * Cria uma instância do handler associada à URI de login informada.
	 *
	 * @param requestURI URI da rota responsável pelo login
	 */
	public LoginHandler(String requestURI) {
		super(requestURI);
	}

	/**
	 * Encaminha a requisição HTTP conforme o método e o estado de autenticação.
	 * <ul>
	 * <li>{@code POST}: processa as credenciais enviadas no corpo da requisição.</li>
	 * <li>{@code GET} com usuário já autenticado: redireciona para {@link HttpUtils#PAGINA_INICIO}.</li>
	 * <li>Demais casos: delega o tratamento para {@link HandlerBasico#tratar(HttpExchange)}.</li>
	 * </ul>
	 *
	 * @param exchange troca HTTP contendo requisição e resposta
	 * @throws Exception se ocorrer erro ao ler o corpo, autenticar, manipular sessões ou enviar a resposta
	 */
	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		if (HttpUtils.isPost(exchange)) {
			processarLogin(exchange);
		} else if (HttpUtils.isGet(exchange) && AuthUtils.autenticado(exchange)) {
			HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_INICIO);
		} else {
			super.tratar(exchange);
		}
	}

	/**
	 * Lê o JSON de login e senha, autentica o usuário e gerencia a sessão HTTP.
	 * <p>
	 * Em caso de sucesso, invalida qualquer sessão anterior associada ao cookie atual,
	 * registra uma nova sessão para o {@link Usuario} autenticado, define o cookie de sessão
	 * e retorna {@link Resposta#PADRAO}. Quando as credenciais são inválidas, responde com
	 * {@link HttpURLConnection#HTTP_UNAUTHORIZED}.
	 * </p>
	 *
	 * @param exchange troca HTTP da requisição {@code POST} de login
	 * @throws ErroRequisicao se o JSON for inválido ou se {@code login} ou {@code senha} estiverem vazios
	 * @throws Exception se ocorrer falha de SQL traduzida por {@link SqlErrors#traduzir(java.sql.SQLException)}
	 *                   ou erro de I/O ao enviar a resposta HTTP
	 */
	private void processarLogin(HttpExchange exchange) throws Exception {
		String login;
		String senha;
		try {
			JSONObject json = new JSONObject(HttpUtils.getBody(exchange));
			login = json.optString("login", "").trim();
			senha = json.optString("senha", "");
		} catch (JSONException e) {
			throw ErroRequisicao.invalido("Dados de login inválidos.");
		}

		if (login.isEmpty() || senha.isEmpty()) {
			throw ErroRequisicao.invalido("Informe o usuário e a senha.");
		}

		Usuario usuario;
		try {
			usuario = Usuarios.getInstancia().autenticar(login, senha);
		} catch (java.sql.SQLException e) {
			throw SqlErrors.traduzir(e);
		}

		if (usuario == null) {
			HttpUtils.send(exchange, new Resposta(HttpURLConnection.HTTP_UNAUTHORIZED, "Usuário ou senha incorretos."));
			return;
		}

		Sessoes.getInstancia().invalidarSessao(Cookies.getCookieSessao(exchange));
		Cookies.addCookieSessao(exchange, Sessoes.getInstancia().criarSessao(usuario));
		HttpUtils.send(exchange, Resposta.PADRAO);
	}
}