package br.edu.unoesc.ebrick.main;

import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;

import br.edu.unoesc.ebrick.config.Configuracao;
import br.edu.unoesc.ebrick.http.Server;
import br.edu.unoesc.ebrick.http.handlers.ClientesHandler;
import br.edu.unoesc.ebrick.http.handlers.ComprasHandler;
import br.edu.unoesc.ebrick.http.handlers.EstoqueHandler;
import br.edu.unoesc.ebrick.http.handlers.FileHandler;
import br.edu.unoesc.ebrick.http.handlers.FornecedoresHandler;
import br.edu.unoesc.ebrick.http.handlers.HandlerBasico;
import br.edu.unoesc.ebrick.http.handlers.HandlerPadrao;
import br.edu.unoesc.ebrick.http.handlers.InicioHandler;
import br.edu.unoesc.ebrick.http.handlers.LoginHandler;
import br.edu.unoesc.ebrick.http.handlers.LogoutHandler;
import br.edu.unoesc.ebrick.http.handlers.UsuariosHandler;
import br.edu.unoesc.ebrick.http.handlers.VendasHandler;
import br.edu.unoesc.ebrick.sql.SqlConnection;

/**
 * Inicia o &amp;Brick: conecta ao banco e sobe o servidor web.
 * Execute com a pasta E-Brick como diretório de trabalho (é onde fica web/).
 */
public class Main {
	public static void main(String[] args) {
		Configuracao config = new Configuracao();

		if (!Files.isDirectory(HandlerBasico.PASTA_WEB)) {
			System.err.println("Pasta das telas não encontrada: " + HandlerBasico.PASTA_WEB);
			System.err.println("Execute o sistema a partir da pasta E-Brick.");
			System.exit(1);
		}
		if (!iniciarBanco(config) || !iniciarServidor(config.getPorta())) {
			System.exit(1);
		}

		System.out.println();
		System.out.println("&Brick em execução: http://localhost:" + config.getPorta());
		System.out.println("Para encerrar, feche esta janela ou pressione Ctrl+C.");
	}

	private static boolean iniciarBanco(Configuracao config) {
		try {
			SqlConnection.connect(config.getUrlBanco(), config.getUsuarioBanco(), config.getSenhaBanco(),
					config.getConexoesBanco());
			System.out.println("Banco conectado: " + config.getUrlBanco());
			return true;
		} catch (SQLException e) {
			System.err.println("Falha ao conectar ao banco de dados.");
			System.err.println("  URL:     " + config.getUrlBanco());
			System.err.println("  Usuário: " + config.getUsuarioBanco());
			System.err.println("  Motivo:  " + e.getMessage());
			System.err.println();
			System.err.println("Confira se o PostgreSQL está rodando, se o banco \"ebrick\" foi criado com Sql/ebrick.sql");
			System.err.println("e se usuário e senha estão certos em " + Configuracao.ARQUIVO
					+ (config.isArquivoEncontrado() ? "." : " (arquivo não encontrado: usando os valores padrão)."));
			return false;
		}
	}

	private static boolean iniciarServidor(int porta) {
		try {
			Server server = Server.getInstancia();
			server.start(porta);

			server.addListener(new HandlerPadrao("/"));
			server.addListener(new LoginHandler("/login"));
			server.addListener(new LogoutHandler("/logout"));
			server.addListener(new InicioHandler());
			server.addListener(new InicioHandler.SessaoHandler());
			server.addListener(new FileHandler("/lib.js", "web/lib.js"));
			server.addListener(new FileHandler("/lib.css", "web/lib.css"));

			server.addListener(new EstoqueHandler());
			server.addListener(new ComprasHandler());
			server.addListener(new VendasHandler());
			server.addListener(new ClientesHandler());
			server.addListener(new FornecedoresHandler());
			server.addListener(new UsuariosHandler());
			return true;
		} catch (IOException e) {
			System.err.println("Falha ao iniciar o servidor na porta " + porta + ": " + e.getMessage());
			System.err.println("Outra aplicação pode estar usando a porta. Troque servidor.porta em " + Configuracao.ARQUIVO + ".");
			return false;
		}
	}
}
