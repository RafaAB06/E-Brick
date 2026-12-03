package br.edu.unoesc.ebrick.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Carrega configuração pegando primeiro variável de ambiente, depois {@code ebrick.properties}, senão o padrão.
 */
public final class Configuracao {
	public static final String ARQUIVO = "ebrick.properties";

	private final Properties arquivo = new Properties();
	private final boolean arquivoEncontrado;

	/**
	 * Lê {@code ebrick.properties} da pasta atual, se existir.
	 */
	public Configuracao() {
		Path caminho = Path.of(ARQUIVO);
		boolean encontrado = false;

		if (Files.isRegularFile(caminho)) {
			try (InputStream entrada = Files.newInputStream(caminho)) {
				arquivo.load(new java.io.InputStreamReader(entrada, java.nio.charset.StandardCharsets.UTF_8));
				encontrado = true;
			} catch (IOException e) {
				System.err.println("Não foi possível ler " + ARQUIVO + ": " + e.getMessage());
			}
		}
		arquivoEncontrado = encontrado;
	}

	/**
	 * Diz se o arquivo de config foi achado e lido.
	 *
	 * @return {@code true} se leu o arquivo
	 */
	public boolean isArquivoEncontrado() {
		return arquivoEncontrado;
	}

	/**
	 * Pega a URL do banco.
	 *
	 * @return URL JDBC
	 */
	public String getUrlBanco() {
		return valor("EBRICK_DB_URL", "db.url", "jdbc:postgresql://localhost:5432/ebrick");
	}

	/**
	 * Pega o usuário do banco.
	 *
	 * @return usuário do banco
	 */
	public String getUsuarioBanco() {
		return valor("EBRICK_DB_USUARIO", "db.usuario", "postgres");
	}

	/**
	 * Pega a senha do banco.
	 *
	 * @return senha do banco
	 */
	public String getSenhaBanco() {
		return valor("EBRICK_DB_SENHA", "db.senha", "postgres");
	}

	/**
	 * Pega a porta do servidor.
	 *
	 * @return porta configurada
	 */
	public int getPorta() {
		return inteiro("EBRICK_PORTA", "servidor.porta", 7777);
	}

	/**
	 * Pega o limite de conexões do banco.
	 *
	 * @return número de conexões
	 */
	public int getConexoesBanco() {
		return inteiro("EBRICK_DB_CONEXOES", "db.conexoes", 10);
	}

	private String valor(String variavel, String chave, String padrao) {
		String env = System.getenv(variavel);
		if (env != null && !env.isBlank()) return env.trim();

		String prop = arquivo.getProperty(chave);
		if (prop != null && !prop.isBlank()) return prop.trim();

		return padrao;
	}

	private int inteiro(String variavel, String chave, int padrao) {
		String texto = valor(variavel, chave, String.valueOf(padrao));
		try {
			return Integer.parseInt(texto);
		} catch (NumberFormatException e) {
			System.err.printf("Valor inválido para %s: \"%s\". Usando %d.%n", chave, texto, padrao);
			return padrao;
		}
	}
}