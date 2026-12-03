package br.edu.unoesc.ebrick.http.handlers;

import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/** Serve um único arquivo público (ex.: /lib.js, /lib.css). */
public class FileHandler extends Handler {
	private final Path arquivo;

	public FileHandler(String uri, String arquivo) {
		super(uri);
		this.arquivo = Path.of(arquivo);
	}

	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		if (!HttpUtils.isGet(exchange)) {
			HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
		} else if (!exchange.getRequestURI().getPath().equals(getRequestURI())) {
			HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
		} else {
			HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, Files.readAllBytes(arquivo),
					HttpUtils.tipoDoArquivo(arquivo.getFileName().toString()));
		}
	}
}
