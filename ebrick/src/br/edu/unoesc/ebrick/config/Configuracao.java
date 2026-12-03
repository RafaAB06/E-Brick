package br.edu.unoesc.ebrick.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuração do sistema. Ordem de prioridade (o primeiro que existir vale):
 * <ol>
 *   <li>variável de ambiente (ex.: {@code EBRICK_DB_SENHA});</li>
 *   <li>arquivo {@code ebrick.properties} na pasta em que o sistema é executado;</li>
 *   <li>valor padrão.</li>
 * </ol>
 * Assim cada máquina ajusta usuário e senha do banco sem mexer no código.
 */
public final class Configuracao {
	public static final String ARQUIVO = "ebrick.properties";

	private final Properties arquivo = new Properties();
	private final boolean arquivoEncontrado;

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

	public boolean isArquivoEncontrado() {
		return arquivoEncontrado;
	}

	public String getUrlBanco() {
		return valor("EBRICK_DB_URL", "db.url", "jdbc:postgresql://localhost:5432/ebrick");
	}

	public String getUsuarioBanco() {
		return valor("EBRICK_DB_USUARIO", "db.usuario", "postgres");
	}

	public String getSenhaBanco() {
		return valor("EBRICK_DB_SENHA", "db.senha", "postgres");
	}

	public int getPorta() {
		return inteiro("EBRICK_PORTA", "servidor.porta", 7777);
	}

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
