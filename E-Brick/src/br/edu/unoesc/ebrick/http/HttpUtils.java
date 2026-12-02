package br.edu.unoesc.ebrick.http;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;

/**
 * Envio e leitura de requisições HTTP. Texto sempre em UTF-8: sem isso, no
 * Windows com Java 17 os acentos chegam trocados ("JoÃ£o").
 */
public final class HttpUtils {
	private HttpUtils() {}

	public static final String TEXT_HTML = "text/html; charset=UTF-8";
	public static final String TEXT_CSS = "text/css; charset=UTF-8";
	public static final String TEXT_PLAIN = "text/plain; charset=UTF-8";
	public static final String TEXT_JAVASCRIPT = "text/javascript; charset=UTF-8";
	public static final String APPLICATION_JSON = "application/json; charset=UTF-8";

	public static final int SEM_CORPO = -1;
	/** Limite do corpo das requisições (proteção contra envio gigante). */
	private static final int TAMANHO_MAXIMO_CORPO = 1024 * 1024;

	public static final String PAGINA_LOGIN = "/login/index.html";
	public static final String PAGINA_INICIO = "/inicio/index.html";

	private static final Map<String, String> TIPOS = Map.ofEntries(
			Map.entry("html", TEXT_HTML),
			Map.entry("css", TEXT_CSS),
			Map.entry("js", TEXT_JAVASCRIPT),
			Map.entry("json", APPLICATION_JSON),
			Map.entry("svg", "image/svg+xml"),
			Map.entry("png", "image/png"),
			Map.entry("jpg", "image/jpeg"),
			Map.entry("jpeg", "image/jpeg"),
			Map.entry("ico", "image/x-icon"),
			Map.entry("pdf", "application/pdf"),
			Map.entry("txt", TEXT_PLAIN));

	public static boolean isGet(HttpExchange exchange) {
		String metodo = exchange.getRequestMethod();
		return metodo.equalsIgnoreCase("GET") || metodo.equalsIgnoreCase("HEAD");
	}

	public static boolean isPost(HttpExchange exchange) {
		return exchange.getRequestMethod().equalsIgnoreCase("POST");
	}

	/** Tipo do arquivo pela extensão. Módulos JS só rodam com o tipo correto. */
	public static String tipoDoArquivo(String nome) {
		int ponto = nome.lastIndexOf('.');
		String extensao = ponto < 0 ? "" : nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
		return TIPOS.getOrDefault(extensao, "application/octet-stream");
	}

	public static String getBody(HttpExchange exchange) throws IOException {
		try (InputStream entrada = exchange.getRequestBody()) {
			byte[] bytes = entrada.readNBytes(TAMANHO_MAXIMO_CORPO + 1);
			if (bytes.length > TAMANHO_MAXIMO_CORPO) {
				throw new ErroRequisicao(413, "Os dados enviados são grandes demais.");
			}
			return new String(bytes, StandardCharsets.UTF_8);
		}
	}

	public static void send(HttpExchange exchange, Resposta resposta) throws IOException {
		send(exchange, resposta.getCodigo(), resposta.getMensagem().getBytes(StandardCharsets.UTF_8), TEXT_PLAIN);
	}

	public static void send(HttpExchange exchange, int statusCode, JSONArray array) throws IOException {
		send(exchange, statusCode, array.toString().getBytes(StandardCharsets.UTF_8), APPLICATION_JSON);
	}

	public static void send(HttpExchange exchange, int statusCode, JSONObject jsonObject) throws IOException {
		send(exchange, statusCode, jsonObject.toString().getBytes(StandardCharsets.UTF_8), APPLICATION_JSON);
	}

	public static void send(HttpExchange exchange, int statusCode, byte[] bytes, String type) throws IOException {
		exchange.getResponseHeaders().set("Content-Type", type);
		// Sem cache: depois de atualizar o sistema o navegador já usa as telas novas.
		exchange.getResponseHeaders().set("Cache-Control", "no-cache");
		exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");

		boolean head = exchange.getRequestMethod().equalsIgnoreCase("HEAD");
		exchange.sendResponseHeaders(statusCode, head ? SEM_CORPO : bytes.length);
		try (OutputStream saida = exchange.getResponseBody()) {
			if (!head) saida.write(bytes);
		}
	}

	public static void mudarLocation(HttpExchange exchange, String location) throws IOException {
		exchange.getResponseHeaders().set("Location", location);
		enviarHeader(exchange, HttpURLConnection.HTTP_SEE_OTHER);
	}

	public static void enviarHeader(HttpExchange exchange, int codigo) throws IOException {
		exchange.sendResponseHeaders(codigo, SEM_CORPO);
		exchange.close();
	}
}
