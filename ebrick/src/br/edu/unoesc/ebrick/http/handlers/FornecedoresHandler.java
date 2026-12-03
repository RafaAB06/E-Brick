package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorFactory;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorRepository;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Handler da aba Fornecedores (RF03) para consulta e CRUD de fornecedores.
 */
public final class FornecedoresHandler extends HandlerAba {
	private final FornecedorRepository fornecedores = FornecedorRepository.getInstancia();

	/**
	 * Registra as rotas da aba Fornecedores e suas permissões.
	 */
	public FornecedoresHandler() {
		super(Aba.FORNECEDORES);

		rota("buscar_fornecedores", null, this::buscarFornecedores);
		rota("adicionar_fornecedor", Permissoes.CADASTRAR_FORNECEDOR, this::adicionarFornecedor);
		rota("atualizar_fornecedor", Permissoes.EDITAR_FORNECEDOR, this::atualizarFornecedor);
		// Não existe permissão própria para excluir fornecedor: quem edita, exclui.
		rota("excluir_fornecedor", Permissoes.EDITAR_FORNECEDOR, this::excluirFornecedor);
	}

	/**
	 * Lista fornecedores paginados conforme os filtros da requisição.
	 *
	 * @param r requisição com parâmetros de paginação e busca
	 * @return lista JSON de fornecedores
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object buscarFornecedores(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(fornecedores.listar(p.pesquisa(), p.ordem(), p.inicio(), p.qtd()));
	}

	/**
	 * Cadastra um novo fornecedor a partir dos dados recebidos.
	 *
	 * @param r requisição com os dados do fornecedor
	 * @return objeto JSON contendo o {@code id} gerado
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object adicionarFornecedor(Requisicao r) throws SQLException {
		long id = fornecedores.inserir(FornecedorFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Atualiza os dados de um fornecedor existente.
	 *
	 * @param r requisição com o {@code id} e os novos dados do fornecedor
	 * @return {@code null} para resposta padrão de sucesso
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object atualizarFornecedor(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Fornecedor inválido.");
		fornecedores.atualizar(FornecedorFactory.fromDados(r.dados(), id));
		return null;
	}

	/**
	 * Exclui o fornecedor correspondente ao {@code id} informado.
	 *
	 * @param r requisição com o {@code id} do fornecedor
	 * @return {@code null} para resposta padrão de sucesso
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object excluirFornecedor(Requisicao r) throws SQLException {
		fornecedores.excluir(r.dados().id("id", "Fornecedor inválido."));
		return null;
	}
}