package br.com.sistemacrmerp.cobranca.interno;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

/**
 * Dias úteis bancários, com os feriados nacionais e o Carnaval. Não conhece feriados locais.
 */
final class DiasUteis {

    private static final Set<MonthDay> FERIADOS_FIXOS = Set.of(MonthDay.of(1, 1), MonthDay.of(4, 21),
            MonthDay.of(5, 1), MonthDay.of(9, 7), MonthDay.of(10, 12), MonthDay.of(11, 2), MonthDay.of(11, 15),
            MonthDay.of(11, 20), MonthDay.of(12, 25));

    private DiasUteis() {
    }

    /** A própria data, se for dia útil, ou o primeiro dia útil seguinte. */
    static LocalDate ajustar(LocalDate data) {
        LocalDate dia = data;
        while (!util(dia)) {
            dia = dia.plusDays(1);
        }
        return dia;
    }

    static boolean util(LocalDate data) {
        if (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY
                || FERIADOS_FIXOS.contains(MonthDay.from(data))) {
            return false;
        }
        LocalDate pascoa = pascoa(data.getYear());
        // Segunda e terça de Carnaval, Sexta-feira Santa e Corpus Christi.
        return !Set.of(pascoa.minusDays(48), pascoa.minusDays(47), pascoa.minusDays(2), pascoa.plusDays(60))
                .contains(data);
    }

    /** Domingo de Páscoa no calendário gregoriano, pelo algoritmo de Meeus. */
    static LocalDate pascoa(int ano) {
        int a = ano % 19;
        int b = ano / 100;
        int c = ano % 100;
        int d = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30;
        int e = (32 + 2 * (b % 4) + 2 * (c / 4) - d - c % 4) % 7;
        int f = d + e - 7 * ((a + 11 * d + 22 * e) / 451) + 114;
        return LocalDate.of(ano, f / 31, f % 31 + 1);
    }
}
