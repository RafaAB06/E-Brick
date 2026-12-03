package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.clientes.ClienteFactory;
import br.edu.unoesc.ebrick.entities.clientes.ClienteRepository;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Handler da aba Clientes para consulta e CRUD de clientes.
 */
public final class ClientesHandler extends HandlerAba {
	private final ClienteRepository clientes = ClienteRepository.getInstancia();

	/**
	 * Registra as rotas da aba Clientes e suas permissões.
	 */
	public ClientesHandler() {
		super(Aba.CLIENTES);

		rota("buscar_clientes", null, this::buscarClientes);
		rota("adicionar_cliente", Permissoes.CADASTRAR_CLIENTE, this::adicionarCliente);
		rota("atualizar_cliente", Permissoes.EDITAR_CLIENTE, this::atualizarCliente);
		// Não existe permissão própria para excluir cliente: quem edita, exclui.
		rota("excluir_cliente", Permissoes.EDITAR_CLIENTE, this::excluirCliente);
	}

	/**
	 * Lista clientes filtrados e paginados.
	 *
	 * @param r requisição com parâmetros de busca, ordem e paginação
	 * @return lista JSON de clientes
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object buscarClientes(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(clientes.listar(p.pesquisa(), p.ordem(), p.inicio(), p.qtd()));
	}

	/**
	 * Cadastra um novo cliente e retorna seu {@code id}.
	 *
	 * @param r requisição com os dados do cliente
	 * @return JSON com o {@code id} gerado
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object adicionarCliente(Requisicao r) throws SQLException {
		long id = clientes.inserir(ClienteFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Atualiza os dados de um cliente existente.
	 *
	 * @param r requisição com {@code id} e novos dados do cliente
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object atualizarCliente(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Cliente inválido.");
		clientes.atualizar(ClienteFactory.fromDados(r.dados(), id));
		return null;
	}

	/**
	 * Exclui o cliente informado.
	 *
	 * @param r requisição com o {@code id} do cliente
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object excluirCliente(Requisicao r) throws SQLException {
		clientes.excluir(r.dados().id("id", "Cliente inválido."));
		return null;
	}
}