package br.edu.unoesc.ebrick.validator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

import br.edu.unoesc.ebrick.http.ErroRequisicao;

/**
 * Valida e padroniza campos digitados antes de irem pro banco.
 */
public final class Validator {
	private Validator() {}

	public static final Set<String> UFS = Set.of("AC", "AL", "AP", "AM", "BA", "CE", "DF", "ES", "GO", "MA",
			"MT", "MS", "MG", "PA", "PB", "PR", "PE", "PI", "RJ", "RN", "RS", "RO", "RR", "SC", "SP", "SE", "TO");

	private static final String REGEX_EMAIL = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
	private static final BigDecimal MAXIMO_VALOR = new BigDecimal("9999999999.99");

	/**
	 * Tira tudo que não é dígito do texto.
	 *
	 * @param texto texto de entrada
	 * @return só dígitos, ou vazio se for nulo
	 */
	public static String digitos(String texto) {
		return texto == null ? "" : texto.replaceAll("\\D", "");
	}

	/**
	 * Confere se o texto tem 11 dígitos numéricos.
	 *
	 * @param cpf CPF só com dígitos
	 * @return true se tiver 11 dígitos
	 */
	public static boolean validarCPF(String cpf) {
		return cpf != null && cpf.matches("^[0-9]{11}$");
	}

	/**
	 * Confere se o texto tem 14 dígitos numéricos.
	 *
	 * @param cnpj CNPJ só com dígitos
	 * @return true se tiver 14 dígitos
	 */
	public static boolean validarCNPJ(String cnpj) {
		return cnpj != null && cnpj.matches("^[0-9]{14}$");
	}

	/**
	 * Confere se o telefone tem 10 ou 11 dígitos numéricos.
	 *
	 * @param telefone telefone só com dígitos
	 * @return true se tiver 10 ou 11 dígitos
	 */
	public static boolean validarTelefone(String telefone) {
		return telefone != null && telefone.matches("^[0-9]{10,11}$");
	}

	/**
	 * Exige CPF válido e devolve só os dígitos.
	 *
	 * @param texto CPF digitado
	 * @return CPF com 11 dígitos
	 */
	public static String cpf(String texto) {
		String cpf = digitos(texto);
		if (!validarCPF(cpf)) throw ErroRequisicao.invalido("O CPF precisa ter 11 dígitos.");
		return cpf;
	}

	/**
	 * Exige CNPJ válido e devolve só os dígitos.
	 *
	 * @param texto CNPJ digitado
	 * @return CNPJ com 14 dígitos
	 */
	public static String cnpj(String texto) {
		String cnpj = digitos(texto);
		if (!validarCNPJ(cnpj)) throw ErroRequisicao.invalido("O CNPJ precisa ter 14 dígitos.");
		return cnpj;
	}

	/**
	 * Valida CNPJ opcional e devolve formatado com pontuação.
	 *
	 * @param texto CNPJ digitado ou vazio
	 * @return CNPJ formatado, ou null se vazio
	 */
	public static String cnpjFormatado(String texto) {
		if (digitos(texto).isEmpty()) return null;
		String cnpj = cnpj(texto);
		return cnpj.replaceFirst("^(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})$", "$1.$2.$3/$4-$5");
	}

	/**
	 * Valida telefone opcional e devolve formatado com DDD.
	 *
	 * @param texto telefone digitado ou vazio
	 * @return telefone formatado, ou null se vazio
	 */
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

	/**
	 * Valida e-mail opcional e remove espaços das pontas.
	 *
	 * @param texto e-mail digitado ou vazio
	 * @return e-mail limpo, ou null se vazio
	 */
	public static String email(String texto) {
		if (texto == null || texto.isBlank()) return null;
		String email = texto.trim();
		if (email.length() > 150 || !email.matches(REGEX_EMAIL)) {
			throw ErroRequisicao.invalido("Confira o e-mail: ele parece incompleto.");
		}
		return email;
	}

	/**
	 * Valida UF opcional e devolve em maiúsculo.
	 *
	 * @param texto sigla do estado ou vazio
	 * @return UF em maiúsculo, ou null se vazio
	 */
	public static String uf(String texto) {
		if (texto == null || texto.isBlank()) return null;
		String uf = texto.trim().toUpperCase();
		if (!UFS.contains(uf)) throw ErroRequisicao.invalido("Estado inválido.");
		return uf;
	}

	/**
	 * Valida valor monetário não negativo com 2 casas decimais.
	 *
	 * @param valor valor informado
	 * @param nomeCampo nome do campo usado nas mensagens de erro
	 * @return valor arredondado para 2 casas
	 */
	public static BigDecimal dinheiro(BigDecimal valor, String nomeCampo) {
		if (valor == null) throw ErroRequisicao.invalido("Informe " + nomeCampo + ".");
		if (valor.signum() < 0) throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " não pode ser negativo.");
		BigDecimal arredondado = valor.setScale(2, RoundingMode.HALF_UP);
		if (arredondado.compareTo(MAXIMO_VALOR) > 0) throw ErroRequisicao.invalido(primeiraMaiuscula(nomeCampo) + " é grande demais.");
		return arredondado;
	}

	/**
	 * Valida quantidade maior que zero com 3 casas decimais.
	 *
	 * @param valor quantidade informada
	 * @param produto nome do produto usado nas mensagens de erro
	 * @return quantidade arredondada para 3 casas
	 */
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

	/**
	 * Valida quantidade zero ou maior com 3 casas decimais.
	 *
	 * @param valor quantidade informada
	 * @param nomeCampo nome do campo usado nas mensagens de erro
	 * @return quantidade arredondada para 3 casas
	 */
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