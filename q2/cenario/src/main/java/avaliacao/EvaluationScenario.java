package avaliacao;

import com.recurrence.contract.Recurrence;
import com.recurrence.contract.config.ProviderConfig;
import com.recurrence.exception.ApiError;
import com.recurrence.exception.RecurrenceApiException;
import com.recurrence.exception.RecurrenceValidationException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Cenário da Q2: executa os 24 casos do protocolo no provedor indicado por
 * {@code RECURRENCE_PROVIDER} e grava o registro em
 * {@code ../resultados/execucao-<n>-<provedor>-<AAAA-MM-DD>.csv}.
 *
 * <p>O fluxo é o mesmo nos dois provedores: não há condicional sobre o provedor. A configuração
 * vem de {@code ProviderConfig.fromEnv()} e os dados do sandbox, de {@link Fixtures}.</p>
 *
 * <p>Uso: {@code EvaluationScenario <execucao>}. A versão da biblioteca vem de
 * {@code Q2_VERSAO_SDK} (o {@code run.sh} preenche com o commit do clone em {@code .sdk/}).</p>
 */
public final class EvaluationScenario {

    private static final Path FIXTURES = Path.of("fixtures");
    private static final Path RESULTADOS = Path.of("..", "resultados");

    private EvaluationScenario() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !args[0].matches("[1-9][0-9]*")) {
            System.err.println("uso: EvaluationScenario <execucao>   (1, 2 ou 3)");
            System.exit(2);
        }
        int execucao = Integer.parseInt(args[0]);

        Fixtures fixtures = Fixtures.carregar(FIXTURES);
        List<String> ausentes = fixtures.variaveisAusentes();
        if (!ausentes.isEmpty()) {
            System.err.println("Credenciais ausentes. Defina: " + String.join(", ", ausentes));
            System.exit(3);
        }
        String provedor = System.getenv(Fixtures.VARIAVEL_PROVEDOR).trim().toUpperCase(Locale.ROOT);
        String versaoSdk = System.getenv().getOrDefault("Q2_VERSAO_SDK", "desconhecida");

        Path arquivo = RESULTADOS.resolve(String.format("execucao-%d-%s-%s.csv", execucao, fixtures.nome(), LocalDate.now()));
        if (Files.exists(arquivo)) {
            System.err.println("Registro já existe, nada foi executado: " + arquivo);
            System.exit(4);
        }

        Recurrence recurrence = Recurrence.config(ProviderConfig.fromEnv());
        Contexto contexto = new Contexto();
        contexto.put(Contexto.DADOS, new Dados(LocalDateTime.now()));

        try (Registro registro = new Registro(arquivo)) {
            for (Casos.Caso caso : Casos.lista(fixtures)) {
                Registro.Linha linha = executar(caso, recurrence, contexto, execucao, provedor, versaoSdk);
                registro.gravar(linha);
                System.out.printf("%2d %-42s %-22s %6d ms  %s%n", caso.numero(), caso.operacao(),
                        linha.classe().rotulo(), linha.tempoMs(), linha.observacao());
            }
        }
        System.out.println("Registro: " + arquivo.normalize());
    }

    /** Executa um caso (com a espera dos casos 18 a 20), aplica o oráculo e classifica. */
    static Registro.Linha executar(Casos.Caso caso, Recurrence recurrence, Contexto contexto,
                                   int execucao, String provedor, String versaoSdk) throws InterruptedException {
        String data = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        List<String> faltando = contexto.ausentes(caso.requer());
        if (!faltando.isEmpty()) {
            return new Registro.Linha(data, execucao, provedor, versaoSdk, caso.numero(), caso.operacao(),
                    Classe.NAO_EXECUTADO, "", "", 0, 0, "depende de: " + String.join(", ", faltando));
        }

        List<Verificacao> oraculo = Oraculo.TABELA.get(caso.numero());
        long inicioEspera = System.nanoTime();
        long limite = Dados.ESPERA_LIMITE.toNanos();
        int tentativas = 0;
        long tempoMs;
        Object resultado;
        Exception erro;
        List<Verificacao.Campo> campos;
        while (true) {
            tentativas++;
            long inicio = System.nanoTime();
            try {
                resultado = caso.acao().executar(recurrence, contexto);
                erro = null;
            } catch (Exception e) {
                resultado = null;
                erro = e;
            }
            tempoMs = (System.nanoTime() - inicio) / 1_000_000;
            Object avaliado = resultado;
            campos = erro == null
                    ? oraculo.stream().map(v -> v.avaliar(avaliado, contexto)).toList()
                    : List.of();
            boolean atende = erro == null && campos.stream().allMatch(Verificacao.Campo::ok)
                    && caso.pronto().test(resultado);
            long decorrido = System.nanoTime() - inicioEspera;
            boolean continuar = caso.comEspera() && !atende && !(erro instanceof RecurrenceValidationException)
                    && decorrido + Dados.ESPERA_INTERVALO.toNanos() <= limite;
            if (!continuar) {
                break;
            }
            Thread.sleep(Dados.ESPERA_INTERVALO.toMillis());
        }

        if (resultado != null) {
            caso.guardar().guardar(resultado, contexto);
        }

        Classe classe = classificar(erro, campos, tentativas);
        StringBuilder observacao = new StringBuilder();
        if (caso.comEspera()) {
            observacao.append("espera_ms=").append((System.nanoTime() - inicioEspera) / 1_000_000);
            if (erro == null && !caso.pronto().test(resultado)) {
                observacao.append("; sem item com id ao fim da espera");
            }
        }
        if (erro != null) {
            observacao.append(observacao.length() > 0 ? "; " : "").append(descreverErro(erro));
        }
        String camposTexto = campos.stream().map(Verificacao.Campo::formatado).collect(Collectors.joining(";"));
        return new Registro.Linha(data, execucao, provedor, versaoSdk, caso.numero(), caso.operacao(), classe,
                tipoDoErro(erro), camposTexto, tentativas, tempoMs, Registro.higienizar(observacao.toString()));
    }

    /**
     * Regras do protocolo: exceção lançada pela biblioteca antes da chamada (validação) é
     * recusada; outra exceção é falha; retorno que não atende ao oráculo é falha silenciosa; o
     * que só atende depois de mais de uma tentativa é portável com condição.
     */
    static Classe classificar(Exception erro, List<Verificacao.Campo> campos, int tentativas) {
        if (erro instanceof RecurrenceValidationException) {
            return Classe.RECUSADA;
        }
        if (erro != null) {
            return Classe.FALHA;
        }
        if (!campos.stream().allMatch(Verificacao.Campo::ok)) {
            return Classe.FALHA_SILENCIOSA;
        }
        return tentativas > 1 ? Classe.PORTAVEL_COM_CONDICAO : Classe.PORTAVEL;
    }

    private static String tipoDoErro(Exception erro) {
        if (erro == null) {
            return "";
        }
        if (erro instanceof RecurrenceApiException api) {
            return api.getClass().getSimpleName() + "/" + api.getCategory() + "/" + api.getStatusCode();
        }
        return erro.getClass().getSimpleName();
    }

    private static String descreverErro(Exception erro) {
        StringBuilder texto = new StringBuilder(String.valueOf(erro.getMessage()));
        if (erro instanceof RecurrenceApiException api && api.getErrors() != null) {
            for (ApiError apiError : api.getErrors()) {
                texto.append(" [").append(apiError.code()).append(": ").append(apiError.message()).append("]");
            }
        }
        return texto.toString();
    }
}
