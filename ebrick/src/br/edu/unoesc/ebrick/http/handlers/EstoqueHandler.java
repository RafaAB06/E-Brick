package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.produtos.Categoria;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoFactory;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoRepository;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Handler da aba Estoque para operações de produtos e categorias.
 */
public final class EstoqueHandler extends HandlerAba {
	private final ProdutoRepository produtos = ProdutoRepository.getInstancia();

	/**
	 * Registra as rotas de produtos e categorias da aba Estoque.
	 */
	public EstoqueHandler() {
		super(Aba.ESTOQUE);

		rota("buscar_produtos", null, this::buscarProdutos);
		rota("categorias", null, r -> Json.lista(produtos.getCategorias()));
		rota("unidades", null, r -> Json.lista(produtos.getUnidadesMedida()));
		rota("adicionar_produto", Permissoes.CADASTRAR_PRODUTO, this::adicionarProduto);
		rota("atualizar_produto", Permissoes.EDITAR_PRODUTO, this::atualizarProduto);
		rota("excluir_produto", Permissoes.EXCLUIR_PRODUTO, this::excluirProduto);

		// Categorias (RF02): mesmas permissões dos produtos.
		rota("buscar_categorias", null, r -> Json.lista(produtos.listarCategorias()));
		rota("adicionar_categoria", Permissoes.CADASTRAR_PRODUTO, this::adicionarCategoria);
		rota("atualizar_categoria", Permissoes.EDITAR_PRODUTO, this::atualizarCategoria);
		rota("excluir_categoria", Permissoes.EXCLUIR_PRODUTO, this::excluirCategoria);
	}

	/**
	 * Insere uma nova categoria e retorna seu {@code id}.
	 *
	 * @param r requisição com os dados da categoria
	 * @return JSON com o {@code id} gerado
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object adicionarCategoria(Requisicao r) throws SQLException {
		long id = produtos.inserirCategoria(categoria(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Atualiza uma categoria existente.
	 *
	 * @param r requisição com {@code id} e novos dados da categoria
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object atualizarCategoria(Requisicao r) throws SQLException {
		produtos.atualizarCategoria(categoria(r.dados(), r.dados().id("id", "Categoria inválida.")));
		return null;
	}

	/**
	 * Exclui a categoria informada.
	 *
	 * @param r requisição com o {@code id} da categoria
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object excluirCategoria(Requisicao r) throws SQLException {
		produtos.excluirCategoria(r.dados().id("id", "Categoria inválida."));
		return null;
	}

	/**
	 * Valida e constrói uma {@link Categoria} a partir dos dados recebidos.
	 *
	 * @param dados dados de entrada da requisição
	 * @param id identificador da categoria
	 * @return instância validada de {@link Categoria}
	 * @throws ErroRequisicao se o nome ou a descrição forem inválidos
	 */
	private static Categoria categoria(Dados dados, long id) {
		String nome = dados.textoObrigatorio("nome", "Informe o nome da categoria.");
		if (nome.length() > 100) throw ErroRequisicao.invalido("O nome pode ter no máximo 100 caracteres.");
		String descricao = dados.textoMaximo("descricao", 255, "A descrição");
		return new Categoria(id, nome, descricao.isEmpty() ? null : descricao);
	}

	/**
	 * Lista produtos filtrados e paginados.
	 *
	 * @param r requisição com parâmetros de busca, situação e paginação
	 * @return lista JSON de produtos
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object buscarProdutos(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(produtos.listar(p.pesquisa(), r.dados().texto("situacao"), p.ordem(), p.inicio(), p.qtd()));
	}

	/**
	 * Insere um novo produto e retorna seu {@code id}.
	 *
	 * @param r requisição com os dados do produto
	 * @return JSON com o {@code id} gerado
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object adicionarProduto(Requisicao r) throws SQLException {
		long id = produtos.inserir(ProdutoFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Atualiza um produto existente.
	 *
	 * @param r requisição com {@code id} e novos dados do produto
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object atualizarProduto(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Produto inválido.");
		produtos.atualizar(ProdutoFactory.fromDados(r.dados(), id));
		return null;
	}

	/**
	 * Exclui o produto informado.
	 *
	 * @param r requisição com o {@code id} do produto
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object excluirProduto(Requisicao r) throws SQLException {
		produtos.excluir(r.dados().id("id", "Produto inválido."));
		return null;
	}
}