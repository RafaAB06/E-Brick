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

public class LoginHandler extends HandlerBasico {
	public LoginHandler(String requestURI) {
		super(requestURI);
	}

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

		// Mesma mensagem para usuário e senha errados: não revela quais logins existem.
		if (usuario == null) {
			HttpUtils.send(exchange, new Resposta(HttpURLConnection.HTTP_UNAUTHORIZED, "Usuário ou senha incorretos."));
			return;
		}

		// Sempre uma sessão nova no login (evita reaproveitar um token antigo).
		Sessoes.getInstancia().invalidarSessao(Cookies.getCookieSessao(exchange));
		Cookies.addCookieSessao(exchange, Sessoes.getInstancia().criarSessao(usuario));
		HttpUtils.send(exchange, Resposta.PADRAO);
	}
}
