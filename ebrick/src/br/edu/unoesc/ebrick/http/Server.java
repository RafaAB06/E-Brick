package br.edu.unoesc.ebrick.http;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

import br.edu.unoesc.ebrick.http.handlers.Handler;

/**
 * Servidor HTTP singleton baseado em {@link HttpServer} com pool de threads fixo.
 */
public final class Server {
	private static final Server instancia = new Server();
	private static final int THREADS = 25;

	private HttpServer server;
	private ExecutorService executor;

	private Server() {}

	/**
	 * Retorna a instância singleton do servidor.
	 *
	 * @return instância de {@link Server}
	 */
	public static Server getInstancia() {
		return instancia;
	}

	/**
	 * Inicia o servidor HTTP na porta informada.
	 *
	 * @param port porta TCP de escuta
	 * @throws IOException se falhar ao criar ou iniciar o servidor
	 */
	public void start(int port) throws IOException {
		server = HttpServer.create(new InetSocketAddress(port), 0);
		executor = Executors.newFixedThreadPool(THREADS);
		server.setExecutor(executor);
		server.start();
	}

	/**
	 * Encerra o servidor HTTP e o pool de threads.
	 *
	 * @throws IllegalStateException se o servidor ainda não tiver sido iniciado
	 */
	public void shutdown() {
		exigirIniciado();
		server.stop(1);
		executor.shutdown();
	}

	/**
	 * Registra um {@link Handler} na URI configurada nele.
	 *
	 * @param handler handler a ser registrado
	 * @throws IllegalStateException se o servidor ainda não tiver sido iniciado
	 */
	public void addListener(Handler handler) {
		exigirIniciado();
		server.createContext(handler.getRequestURI(), handler);
	}

	/**
	 * Garante que o servidor foi iniciado antes de operar sobre ele.
	 *
	 * @throws IllegalStateException se {@link #server} for {@code null}
	 */
	private void exigirIniciado() {
		if (server == null) {
			throw new IllegalStateException("O servidor ainda não foi iniciado: chame start() antes.");
		}
	}
}