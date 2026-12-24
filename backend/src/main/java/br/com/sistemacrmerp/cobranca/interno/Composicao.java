package br.com.sistemacrmerp.cobranca.interno;

import java.math.BigDecimal;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * Partes do valor cobrado. São mantidas separadas porque cada uma tem destino próprio no plano.
 *
 * @param contribuicaoParticipante   contribuição normal do participante
 * @param contribuicaoPatronal       contribuição normal do patrocinador, também paga pelo autopatrocinado
 * @param contribuicaoExtraordinaria contribuição para déficit ou serviço passado
 * @param custeioAdministrativo      custeio das despesas administrativas
 */
@Embeddable
record Composicao(
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal contribuicaoParticipante,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal contribuicaoPatronal,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal contribuicaoExtraordinaria,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal custeioAdministrativo) {

    BigDecimal total() {
        return contribuicaoParticipante.add(contribuicaoPatronal).add(contribuicaoExtraordinaria)
                .add(custeioAdministrativo);
    }
}
