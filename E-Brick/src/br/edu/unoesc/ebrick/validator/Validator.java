package br.edu.unoesc.ebrick.validator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

import br.edu.unoesc.ebrick.http.ErroRequisicao;

/**
 * Validação e padronização dos dados digitados.
 *
 * Formato gravado no banco (o mesmo dos dados iniciais do ebrick.sql):
 * <ul>
 *   <li>CPF/CNPJ de cliente: só dígitos (CHECK da tabela);</li>
 *   <li>CNPJ de fornecedor: 00.000.000/0000-00 (VARCHAR(18));</li>
 *   <li>telefone: (00) 00000-0000 ou (00) 0000-0000.</li>
 * </ul>
 */
public final class Validator {
	private Validator() {}

	public static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA",
			"MT", "MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

	private static final String REGEX_EMAIL = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
	private static final BigDecimal MAXIMO_VALOR = new BigDecimal("9999999999.99");

	public static String digitos(String texto) {
		return texto == null ? "" : texto.replaceAll("\\D", "");
	}

	public static boolean validarCPF(String cpf) {
		return cpf != null && cpf.matches("^[0-9]{11}$");
	}

	public static boolean validarCNPJ(String cnpj) {
		return cnpj != null && cnpj.matches("^[0-9]{14}$");
	}

	public static boolean validarTelefone(String telefone) {
		return telefone != null && telefone.matches("^[0-9]{10,11}$");
	}

	/** CPF obrigatório, devolvido só com dígitos. */
	public static String cpf(String texto) {
		String cpf = digitos(texto);
		if (!validarCPF(cpf)) throw ErroRequisicao.invalido("O CPF precisa ter 11 dígitos.");
		return cpf;
	}

	/** CNPJ obrigatório, devolvido só com dígitos. */
	public static String cnpj(String texto) {
		String cnpj = digitos(texto);
		if (!validarCNPJ(cnpj)) throw ErroRequisicao.invalido("O CNPJ precisa ter 14 dígitos.");
		return cnpj;
	}

	/** CNPJ opcional no formato 00.000.000/0000-00; null quando vazio. */
	public static String cnpjFormatado(String texto) {
		if (digitos(texto).isEmpty()) return null;
		String cnpj = cnpj(texto);
		return cnpj.replaceFirst("^(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})$", "$1.$2.$3/$4-$5");
	}

	/** Telefone opcional no formato (00) 00000-0000; null quando vazio. */
	public static String telefoneFormatado(String texto) {
		String telefone = digitos(texto);
		if (telefone.isEmpty()) return null;
		if (!validarTelefone(telefone)) {
			throw ErroRequisicao.invalido("Informe o telefone com DDD (10 ou 11 dígitos).");
		}
		return telefone.length() == 11
				? telefone.replaceFirst("^(\\d{2})(\\d{5})(\\d{4})$", "($1) $2-$3")
				: telefone.replaceFirst("^(\\d{2})(\\d{4})(\\d{4})$", "($1) $2-$3");
	}

	/** E-mail opcional; null quando vazio. */
	public static String email(String texto) {
		if (texto == null || texto.isBlank()) return null;
		String email = texto.trim();
		if (email.length() > 150 || !email.matches(REGEX_EMAIL)) {
			throw ErroRequisicao.invalido("Confira o e-mail: ele parece incompleto.");
		}
		return email;
	}

	/** Sigla do estado opcional; null quando vazia. */
	public static String uf(String texto) {
		if (texto == null || texto.isBlank()) return null;
		String uf = texto.trim().toUpperCase();
		if (!UFS.contains(uf)) throw ErroRequisicao.invalido("Estado inválido.");
		return uf;
	}

	/** Valor em dinheiro: 2 casas, sem negativo. */
	public static BigDecimal dinheiro(BigDecimal valor, String nomeCampo) {
		if (valor == null) throw ErroRequisicao.invalido("Informe " + nomeCampo + ".");
		if (valor.signum() < 0) throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " não pode ser negativo.");
		BigDecimal arredondado = valor.setScale(2, RoundingMode.HALF_UP);
		if (arredondado.compareTo(MAXIMO_VALOR) > 0) throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " é grande demais.");
		return arredondado;
	}

	/** Quantidade: 3 casas (NUMERIC(12,3)), maior que zero. */
	public static BigDecimal quantidade(BigDecimal valor, String produto) {
		if (valor == null || valor.signum() <= 0) {
			throw ErroRequisicao.invalido("A quantidade de " + produto + " deve ser maior que zero.");
		}
		BigDecimal arredondado = valor.setScale(3, RoundingMode.HALF_UP);
		if (arredondado.signum() <= 0) {
			throw ErroRequisicao.invalido("A quantidade de " + produto + " deve ser maior que zero.");
		}
		if (arredondado.precision() - arredondado.scale() > 9) {
			throw ErroRequisicao.invalido("A quantidade de " + produto + " é grande demais.");
		}
		return arredondado;
	}

	/** Quantidade mínima de estoque: 3 casas, zero ou mais. */
	public static BigDecimal quantidadeNaoNegativa(BigDecimal valor, String nomeCampo) {
		if (valor == null || valor.signum() < 0) {
			throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " deve ser zero ou mais.");
		}
		BigDecimal arredondado = valor.setScale(3, RoundingMode.HALF_UP);
		if (arredondado.precision() - arredondado.scale() > 9) {
			throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " é grande demais.");
		}
		return arredondado;
	}

	private static String primeiraMaiuscula(String texto) {
		return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
	}
}
