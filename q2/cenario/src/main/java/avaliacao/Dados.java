package avaliacao;

import com.recurrence.contract.domain.commons.Amount;
import com.recurrence.contract.domain.commons.PlanInterval;
import com.recurrence.contract.domain.enums.Currency;
import com.recurrence.contract.domain.enums.PlanIntervalType;
import com.recurrence.contract.filters.PageOptions;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Random;

/**
 * Dados de negócio do cenário (protocolo, seção 2): um único conjunto para os dois provedores.
 * Os dados impostos pelo sandbox ficam em {@link Fixtures}.
 */
final class Dados {

    // Plano: valor em reais, mensal, sem período de teste.
    static final Amount PLANO_VALOR = new Amount(5000, Currency.BRL);
    static final Amount PLANO_VALOR_NOVO = new Amount(5500, Currency.BRL);   // caso 5
    static final PlanInterval PLANO_INTERVALO = new PlanInterval(PlanIntervalType.MONTH, 1);

    // Assinatura: novo valor do caso 14.
    static final Amount ASSINATURA_VALOR_NOVO = new Amount(4500, Currency.BRL);

    // Assinante: a união dos campos exigidos pelos dois provedores. O CPF é gerado a cada execução.
    static final String ASSINANTE_NOME = "Fulano de Tal dos Azois Pereira";
    static final String TELEFONE_PAIS = "55";
    static final String TELEFONE_AREA = "11";
    static final String TELEFONE_NUMERO = "999999999";

    // Listagens: primeira página.
    static final int TAMANHO_PAGINA = 15;
    static final PageOptions PRIMEIRA_PAGINA = PageOptions.of(0, TAMANHO_PAGINA);

    // Intervalo do caso 23: os 30 dias anteriores à execução.
    static final Duration INTERVALO_PAGAMENTOS = Duration.ofDays(30);

    // Espera dos casos 18 a 20 (protocolo, seção 4): a cada 10 s, até 90 s, nos dois provedores.
    static final Duration ESPERA_INTERVALO = Duration.ofSeconds(10);
    static final Duration ESPERA_LIMITE = Duration.ofSeconds(90);

    /** Marca da execução, usada no nome do plano, na referência e no e-mail do assinante. */
    final String marca;

    /** CPF do assinante desta execução: válido e diferente a cada execução. */
    final String assinanteCpf;

    Dados(LocalDateTime inicio) {
        this(inicio, new Random());
    }

    Dados(LocalDateTime inicio, Random random) {
        this.marca = inicio.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        this.assinanteCpf = gerarCpf(random);
    }

    /**
     * Gera um CPF válido: 9 dígitos aleatórios e os dois dígitos verificadores. Sequências de
     * um só dígito (000.000.000-00, 111.111.111-11 ...) passam no cálculo, mas são recusadas
     * pelos validadores, então são descartadas.
     */
    static String gerarCpf(Random random) {
        int[] cpf = new int[11];
        do {
            // Gera os 9 primeiros dígitos
            for (int i = 0; i < 9; i++) {
                cpf[i] = random.nextInt(10);
            }

            // Primeiro dígito verificador
            int sum = 0;
            for (int i = 0; i < 9; i++) {
                sum += cpf[i] * (10 - i);
            }
            int remainder = sum % 11;
            cpf[9] = (remainder < 2) ? 0 : 11 - remainder;

            // Segundo dígito verificador
            sum = 0;
            for (int i = 0; i < 10; i++) {
                sum += cpf[i] * (11 - i);
            }
            remainder = sum % 11;
            cpf[10] = (remainder < 2) ? 0 : 11 - remainder;
        } while (Arrays.stream(cpf).distinct().count() == 1);

        // Monta a String
        StringBuilder builder = new StringBuilder();
        for (int digit : cpf) {
            builder.append(digit);
        }
        return builder.toString();
    }

    String planoNome() {
        return "Plano Q2 " + marca;
    }

    String planoNomeNovo() {
        return planoNome() + " (editado)";
    }

    String referencia() {
        return "Q2-" + marca;
    }

    String assinanteEmail() {
        return "assinante.q2." + marca + "@exemplo.com";
    }
}
