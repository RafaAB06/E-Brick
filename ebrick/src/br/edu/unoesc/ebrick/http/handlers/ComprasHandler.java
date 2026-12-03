package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.entities.compras.ComprasFactory;
import br.edu.unoesc.ebrick.entities.compras.ComprasRepository;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorRepository;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoRepository;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Handler da aba Compras para consulta, criação, edição, recebimento e cancelamento de compras.
 */
public final class ComprasHandler extends HandlerAba {
	private static final int LIMITE_SELETOR = 8;

	private final ComprasRepository compras = ComprasRepository.getInstancia();

	/**
	 * Registra as rotas de compras e seletores da aba Compras.
	 */
	public ComprasHandler() {
		super(Aba.COMPRAS);

		rota("buscar_compras", null, this::buscarCompras);
		rota("buscar_compra", null, r -> compras.obter(idCompra(r.dados())).toJsonObject());
		rota("criar_compra", null, this::criarCompra);
		rota("atualizar_compra", null, this::atualizarCompra);
		rota("receber_compra", null, this::receberCompra);
		rota("cancelar_compra", null, this::cancelarCompra);

		// Seletores da tela "Nova compra"
		rota("buscar_fornecedores", null, r -> Json.lista(
				FornecedorRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
		rota("buscar_produtos", null, r -> Json.lista(
				ProdutoRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
	}

	/**
	 * Lista compras filtradas e paginadas.
	 *
	 * @param r requisição com parâmetros de busca, situação e paginação
	 * @return lista JSON de compras
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object buscarCompras(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(compras.listar(p.pesquisa(), r.dados().texto("situacao"), p.ordem(), p.inicio(), p.qtd()));
	}

	/**
	 * Cria uma nova compra com seus itens e retorna seu {@code id}.
	 *
	 * @param r requisição com fornecedor, observação e lista de itens
	 * @return JSON com o {@code id} gerado
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object criarCompra(Requisicao r) throws SQLException {
		Dados d = r.dados();
		long id = compras.criar(
				d.id("id_fornecedor", "Escolha o fornecedor da compra."),
				r.usuario().getId(),
				d.texto("observacao"),
				ComprasFactory.itensFromDados(d.lista("itens")));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Atualiza uma compra e seus itens, retornando seu {@code id}.
	 *
	 * @param r requisição com {@code id_compra}, fornecedor, observação e itens
	 * @return JSON com o {@code id} da compra
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object atualizarCompra(Requisicao r) throws SQLException {
		Dados d = r.dados();
		long id = idCompra(d);
		compras.atualizar(
				id,
				d.id("id_fornecedor", "Escolha o fornecedor da compra."),
				d.texto("observacao"),
				ComprasFactory.itensFromDados(d.lista("itens")));
		return Json.objeto().com("id", id).fim();
	}

	/**
	 * Registra o recebimento da compra informada.
	 *
	 * @param r requisição com {@code id_compra}
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object receberCompra(Requisicao r) throws SQLException {
		compras.receber(idCompra(r.dados()));
		return null;
	}

	/**
	 * Cancela a compra informada.
	 *
	 * @param r requisição com {@code id_compra}
	 * @return {@code null} para resposta padrão
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	private Object cancelarCompra(Requisicao r) throws SQLException {
		compras.cancelar(idCompra(r.dados()));
		return null;
	}

	/**
	 * Extrai e valida o identificador da compra nos dados da requisição.
	 *
	 * @param dados dados de entrada da requisição
	 * @return identificador da compra
	 */
	private static long idCompra(Dados dados) {
		return dados.id("id_compra", "Compra inválida.");
	}
}