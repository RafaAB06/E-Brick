package br.edu.unoesc.ebrick.http;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

import br.edu.unoesc.ebrick.http.handlers.Handler;

public final class Server {
	private static final Server instancia = new Server();
	private static final int THREADS = 25;

	private HttpServer server;
	private ExecutorService executor;

	private Server() {}

	public static Server getInstancia() {
		return instancia;
	}

	public void start(int port) throws IOException {
		server = HttpServer.create(new InetSocketAddress(port), 0);
		executor = Executors.newFixedThreadPool(THREADS);
		server.setExecutor(executor);
		server.start();
	}

	public void shutdown() {
		exigirIniciado();
		server.stop(1);
		executor.shutdown();
	}

	public void addListener(Handler handler) {
		exigirIniciado();
		server.createContext(handler.getRequestURI(), handler);
	}

	private void exigirIniciado() {
		if (server == null) {
			throw new IllegalStateException("O servidor ainda não foi iniciado: chame start() antes.");
		}
	}
}
