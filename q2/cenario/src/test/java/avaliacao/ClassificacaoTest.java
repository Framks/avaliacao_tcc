package avaliacao;

import com.recurrence.exception.RecurrenceNetworkException;
import com.recurrence.exception.RecurrenceValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras de classificação e higienização do registro, sem rede. */
class ClassificacaoTest {

    private static final Verificacao.Campo OK = new Verificacao.Campo("status", "ACTIVE", "ACTIVE", true, false);
    private static final Verificacao.Campo ERRADO = new Verificacao.Campo("status", "ACTIVE", "INACTIVE", false, false);
    private static final Verificacao.Campo INFO = new Verificacao.Campo("contem", "x", "ausente", true, true);

    @Test
    void classifica() {
        assertEquals(Classe.PORTAVEL, EvaluationScenario.classificar(null, List.of(OK, INFO), 1));
        assertEquals(Classe.PORTAVEL_COM_CONDICAO, EvaluationScenario.classificar(null, List.of(OK), 3));
        assertEquals(Classe.FALHA_SILENCIOSA, EvaluationScenario.classificar(null, List.of(OK, ERRADO), 1));
        assertEquals(Classe.RECUSADA, EvaluationScenario.classificar(
                new RecurrenceValidationException("filtro sem suporte"), List.of(), 1));
        assertEquals(Classe.FALHA, EvaluationScenario.classificar(
                new RecurrenceNetworkException("https://x", "timeout", null), List.of(), 1));
    }

    @Test
    void oraculoCobreOs24Casos() {
        for (int caso = 1; caso <= 24; caso++) {
            assertFalse(Oraculo.TABELA.get(caso).isEmpty(), "caso " + caso);
        }
        assertEquals(24, Oraculo.TABELA.size());
    }

    @Test
    void cpfGeradoEhValidoEMudaACadaExecucao() {
        java.util.Random random = new java.util.Random(42);
        java.util.Set<String> gerados = new java.util.HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String cpf = Dados.gerarCpf(random);
            assertEquals(11, cpf.length());
            assertEquals(cpf.charAt(9) - '0', digitoVerificador(cpf, 9), cpf);
            assertEquals(cpf.charAt(10) - '0', digitoVerificador(cpf, 10), cpf);
            assertFalse(cpf.chars().distinct().count() == 1, cpf);
            gerados.add(cpf);
        }
        assertTrue(gerados.size() > 990);
    }

    /** Dígito verificador na posição {@code n} (9 ou 10), pelo módulo 11. */
    private static int digitoVerificador(String cpf, int n) {
        int soma = 0;
        for (int i = 0; i < n; i++) {
            soma += (cpf.charAt(i) - '0') * (n + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    @Test
    void registroNaoGuardaCartaoCpfOuToken() {
        String texto = Registro.higienizar("cartão 5555666677778884, cpf 529.982.247-25, Bearer abc.def APP_USR-123-x");
        assertFalse(texto.contains("5555666677778884"));
        assertFalse(texto.contains("529.982.247-25"));
        assertFalse(texto.contains("abc.def"));
        assertFalse(texto.contains("APP_USR-123"));
    }
}
