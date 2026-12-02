package br.edu.unoesc.ebrick.sql;

import java.net.HttpURLConnection;
import java.sql.SQLException;
import java.util.Map;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import br.edu.unoesc.ebrick.http.ErroRequisicao;

/**
 * Traduz erros do PostgreSQL em mensagens para o usuário.
 *
 * Os textos dependem do nome das constraints (definidos em ebrick.sql), não
 * do texto do erro, que muda conforme o idioma da instalação do PostgreSQL.
 */
public final class SqlErrors {
	private SqlErrors() {}

	public static final String UNIQUE_VIOLATION = "23505";
	public static final String FOREIGN_KEY_VIOLATION = "23503";
	public static final String CHECK_VIOLATION = "23514";
	public static final String NOT_NULL_VIOLATION = "23502";
	public static final String RAISE_EXCEPTION = "P0001";
	public static final String STRING_TOO_LONG = "22001";
	public static final String NUMERIC_OUT_OF_RANGE = "22003";
	public static final String SERIALIZATION_FAILURE = "40001";
	public static final String DEADLOCK = "40P01";

	private static final Map<String, String> REGISTRO_REPETIDO = Map.ofEntries(
			Map.entry("produto_codigo_key", "Já existe um produto com este código."),
			Map.entry("categoria_nome_key", "Já existe uma categoria com este nome."),
			Map.entry("unidade_medida_sigla_key", "Já existe uma unidade com esta sigla."),
			Map.entry("fornecedor_cnpj_key", "Já existe um fornecedor com este CNPJ."),
			Map.entry("pessoa_fisica_pkey", "Já existe um cliente com este CPF."),
			Map.entry("pessoa_juridica_pkey", "Já existe um cliente com este CNPJ."),
			Map.entry("usuario_login_key", "Já existe um usuário com este login."),
			Map.entry("uq_usuario_login_lower", "Já existe um usuário com este login."),
			Map.entry("uk_item_compra_produto", "O mesmo produto foi adicionado duas vezes na compra."),
			Map.entry("uk_item_venda_produto", "O mesmo produto foi adicionado duas vezes na venda."));

	private static final Map<String, String> VALOR_FORA_DA_REGRA = Map.ofEntries(
			Map.entry("ck_item_compra_desconto", "O desconto de um item não pode ser maior que o valor do item."),
			Map.entry("ck_item_venda_desconto", "O desconto de um item não pode ser maior que o valor do item."),
			Map.entry("pessoa_fisica_cpf_check", "O CPF precisa ter 11 dígitos."),
			Map.entry("pessoa_juridica_cnpj_check", "O CNPJ precisa ter 14 dígitos."),
			Map.entry("produto_preco_venda_check", "O preço de venda não pode ser negativo."),
			Map.entry("produto_estoque_minimo_check", "O estoque mínimo não pode ser negativo."),
			Map.entry("pagamento_valor_check", "O valor do pagamento deve ser maior que zero."));

	/** Erro de registro em uso (chave estrangeira) ao excluir. */
	public static boolean emUso(SQLException e) {
		return FOREIGN_KEY_VIOLATION.equals(e.getSQLState());
	}

	/** Converte qualquer SQLException em um erro com código HTTP e mensagem amigável. */
	public static ErroRequisicao traduzir(SQLException e) {
		String estado = e.getSQLState() == null ? "" : e.getSQLState();
		String constraint = constraint(e);

		switch (estado) {
			case RAISE_EXCEPTION:
				// Mensagens escritas nas procedures do banco (ex.: "Compra 3 não possui itens.").
				return ErroRequisicao.conflito(mensagemDoServidor(e));
			case UNIQUE_VIOLATION:
				return ErroRequisicao.conflito(REGISTRO_REPETIDO.getOrDefault(constraint, "Já existe um registro com estes dados."));
			case FOREIGN_KEY_VIOLATION:
				return ErroRequisicao.conflito("Este registro está em uso em outro cadastro e não pode ser alterado ou excluído.");
			case CHECK_VIOLATION:
				return ErroRequisicao.invalido(VALOR_FORA_DA_REGRA.getOrDefault(constraint, "Algum valor está fora do permitido."));
			case NOT_NULL_VIOLATION:
				return ErroRequisicao.invalido("Preencha todos os campos obrigatórios.");
			case STRING_TOO_LONG:
				return ErroRequisicao.invalido("Algum campo passou do tamanho máximo permitido.");
			case NUMERIC_OUT_OF_RANGE:
				return ErroRequisicao.invalido("Algum número é grande demais.");
			case SERIALIZATION_FAILURE:
			case DEADLOCK:
				return ErroRequisicao.conflito("Outra operação mexeu nos mesmos dados agora. Tente novamente.");
			default:
				if (estado.startsWith("08")) {
					return new ErroRequisicao(HttpURLConnection.HTTP_UNAVAILABLE,
							"Sem conexão com o banco de dados. Verifique se o PostgreSQL está em execução.");
				}
				e.printStackTrace();
				return new ErroRequisicao(HttpURLConnection.HTTP_INTERNAL_ERROR,
						"Erro no banco de dados. Tente novamente; se continuar, avise o suporte.");
		}
	}

	private static String constraint(SQLException e) {
		ServerErrorMessage servidor = e instanceof PSQLException psql ? psql.getServerErrorMessage() : null;
		return servidor == null || servidor.getConstraint() == null ? "" : servidor.getConstraint();
	}

	private static String mensagemDoServidor(SQLException e) {
		ServerErrorMessage servidor = e instanceof PSQLException psql ? psql.getServerErrorMessage() : null;
		return servidor != null && servidor.getMessage() != null ? servidor.getMessage() : e.getMessage();
	}
}
