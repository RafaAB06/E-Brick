package br.edu.unoesc.ebrick.sql;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Pool simples de conexões com o PostgreSQL para isolar transações entre requisições.
 */
public final class SqlConnection {
	private static final long ESPERA_MAXIMA_SEGUNDOS = 10;
	private static final int SEGUNDOS_VALIDACAO = 2;

	private static String url;
	private static String usuario;
	private static String senha;
	private static Semaphore vagas;
	private static BlockingQueue<Connection> livres;

	private SqlConnection() {}

	/**
	 * Configura o pool e testa se o banco responde.
	 *
	 * @param url URL JDBC do PostgreSQL
	 * @param usuario usuário do banco
	 * @param senha senha do banco
	 * @param tamanho limite de conexões do pool
	 * @throws SQLException se falhar ao conectar ou validar
	 */
	public static void connect(String url, String usuario, String senha, int tamanho) throws SQLException {
		SqlConnection.url = url;
		SqlConnection.usuario = usuario;
		SqlConnection.senha = senha;
		SqlConnection.vagas = new Semaphore(tamanho, true);
		SqlConnection.livres = new ArrayBlockingQueue<>(tamanho);

		try (Connection teste = getConnection()) {
			if (!teste.isValid(SEGUNDOS_VALIDACAO)) {
				throw new SQLException("O banco de dados não respondeu.");
			}
		}
	}

	/**
	 * Empresta uma conexão do pool; fechar devolve e desfaz transação aberta.
	 *
	 * @return conexão proxy gerenciada pelo pool
	 * @throws SQLException se estourar o tempo de espera ou falhar ao abrir conexão
	 */
	public static Connection getConnection() throws SQLException {
		if (vagas == null) throw new IllegalStateException("SqlConnection.connect() não foi chamado.");

		try {
			if (!vagas.tryAcquire(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS)) {
				throw new SQLException("O banco de dados está ocupado. Tente novamente em instantes.", "08004");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new SQLException("Operação interrompida.", "08004");
		}

		try {
			Connection real = livres.poll();
			if (real != null && !real.isValid(SEGUNDOS_VALIDACAO)) {
				fecharSilenciosamente(real);
				real = null;
			}
			if (real == null) {
				real = DriverManager.getConnection(url, usuario, senha);
			}
			return emprestar(real);
		} catch (SQLException | RuntimeException e) {
			vagas.release();
			throw e;
		}
	}

	private static Connection emprestar(Connection real) {
		InvocationHandler handler = new InvocationHandler() {
			private boolean devolvida = false;

			@Override
			public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
				switch (method.getName()) {
					case "close":
						devolver();
						return null;
					case "isClosed":
						return devolvida || real.isClosed();
					case "unwrap":
					case "isWrapperFor":
						break;
					default:
						if (devolvida) throw new SQLException("Conexão já devolvida ao pool.");
				}
				try {
					return method.invoke(real, args);
				} catch (InvocationTargetException e) {
					throw e.getCause();
				}
			}

			private synchronized void devolver() {
				if (devolvida) return;
				devolvida = true;
				try {
					if (!real.getAutoCommit()) {
						real.rollback();
						real.setAutoCommit(true);
					}
					if (!livres.offer(real)) fecharSilenciosamente(real);
				} catch (SQLException e) {
					fecharSilenciosamente(real);
				} finally {
					vagas.release();
				}
			}
		};
		return (Connection) Proxy.newProxyInstance(
				Connection.class.getClassLoader(), new Class<?>[] { Connection.class }, handler);
	}

	private static void fecharSilenciosamente(Connection connection) {
		try {
			connection.close();
		} catch (SQLException ignorada) {
		}
	}
}