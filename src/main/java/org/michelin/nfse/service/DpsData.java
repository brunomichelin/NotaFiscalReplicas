package org.michelin.nfse.service;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DpsData(
        @NotBlank(message = "Informe a série da DPS.")
        @Pattern(regexp = "\\d{1,5}", message = "A série deve ter de 1 a 5 dígitos.")
        String serieDps,

        @NotBlank(message = "Informe o número da DPS.")
        @Pattern(regexp = "[1-9]\\d{0,14}", message = "O número da DPS deve ter de 1 a 15 dígitos.")
        String numeroDps,

        @NotBlank(message = "Informe o CNPJ do prestador.")
        @Pattern(regexp = "\\d{14}", message = "O CNPJ do prestador deve conter 14 dígitos.")
        String cnpjPrestador,

        @NotBlank(message = "Informe o documento do tomador.")
        @Pattern(regexp = "(\\d{11}|\\d{14})", message = "O tomador deve ter CPF (11 dígitos) ou CNPJ (14 dígitos).")
        String documentoTomador,

        @NotBlank(message = "Informe o nome do tomador.")
        @Size(max = 150, message = "O nome do tomador deve ter no máximo 150 caracteres.")
        String nomeTomador,

        @NotBlank(message = "Informe o município de emissão.")
        @Pattern(regexp = "\\d{7}", message = "O município de emissão deve ser o código IBGE de 7 dígitos.")
        String codigoMunicipioIbge,

        @NotBlank(message = "Informe o código de tributação nacional.")
        @Pattern(regexp = "\\d{6}", message = "O código de tributação nacional deve conter 6 dígitos.")
        String codigoTributacaoNacional,

        @NotBlank(message = "Informe a descrição do serviço.")
        @Size(max = 2000, message = "A descrição do serviço deve ter no máximo 2.000 caracteres.")
        String descricaoServico,

        @NotNull(message = "Informe o valor do serviço.")
        @DecimalMin(value = "0.01", message = "O valor do serviço deve ser maior que zero.")
        @Digits(integer = 13, fraction = 2, message = "O valor deve ter no máximo 13 dígitos inteiros e 2 decimais.")
        BigDecimal valorServico,

        @NotNull(message = "Informe a competência do serviço.")
        LocalDate dataCompetencia,

        @NotBlank(message = "Informe a opção pelo Simples Nacional.")
        @Pattern(regexp = "[123]", message = "Opção pelo Simples Nacional inválida.")
        String opcaoSimplesNacional,

        @NotBlank(message = "Informe a apuração do Simples Nacional.")
        @Pattern(regexp = "[12]", message = "Regime de apuração do Simples Nacional inválido.")
        String regimeApuracaoSimples,

        @NotBlank(message = "Informe o regime especial de tributação.")
        @Pattern(regexp = "[0-5]", message = "Regime especial de tributação inválido.")
        String regimeEspecialTributacao,

        @NotBlank(message = "Informe a situação do ISSQN.")
        @Pattern(regexp = "[1-4]", message = "Situação do ISSQN inválida.")
        String situacaoIssqn,

        @NotBlank(message = "Informe a retenção do ISSQN.")
        @Pattern(regexp = "[1-3]", message = "Tipo de retenção do ISSQN inválido.")
        String retencaoIssqn
) {
}
