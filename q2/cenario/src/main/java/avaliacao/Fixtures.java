package avaliacao;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * Dados de ambiente de teste impostos por cada sandbox (cartão de teste, titular que aprova o
 * pagamento, e-mail de comprador de teste).
 *
 * <p>É o único ponto do cenário que conhece o provedor: o arquivo é escolhido pelo nome em
 * {@code RECURRENCE_PROVIDER} ({@code PAGBANK} → {@code fixtures/pagbank.properties},
 * {@code MERCADO_PAGO} → {@code fixtures/mercadopago.properties}), sem condicional.</p>
 */
final class Fixtures {

    static final String VARIAVEL_PROVEDOR = "RECURRENCE_PROVIDER";

    private final String nome;
    private final Properties valores;

    private Fixtures(String nome, Properties valores) {
        this.nome = nome;
        this.valores = valores;
    }

    static Fixtures carregar(Path pasta) {
        String provedor = System.getenv(VARIAVEL_PROVEDOR);
        if (provedor == null || provedor.isBlank()) {
            throw new IllegalStateException("variável " + VARIAVEL_PROVEDOR + " ausente");
        }
        String nome = provedor.trim().toLowerCase(Locale.ROOT).replace("_", "");
        Path arquivo = pasta.resolve(nome + ".properties");
        Properties valores = new Properties();
        try (Reader reader = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            valores.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("fixtures não encontradas para " + provedor + ": " + arquivo, e);
        }
        return new Fixtures(nome, valores);
    }

    /** Nome usado no arquivo de registro ({@code pagbank} ou {@code mercadopago}). */
    String nome() {
        return nome;
    }

    String get(String chave) {
        String valor = valores.getProperty(chave);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("fixture ausente: " + chave + " em " + nome + ".properties");
        }
        return valor.trim();
    }

    String getOrDefault(String chave, String padrao) {
        String valor = valores.getProperty(chave);
        return valor == null || valor.isBlank() ? padrao : valor.trim();
    }

    int getInt(String chave) {
        return Integer.parseInt(get(chave));
    }

    /** Nomes das variáveis de ambiente obrigatórias que não estão definidas (os valores nunca são lidos aqui). */
    List<String> variaveisAusentes() {
        List<String> ausentes = new ArrayList<>();
        for (String variavel : getOrDefault("env.obrigatorias", "").split(",")) {
            String nomeVariavel = variavel.trim();
            String valor = nomeVariavel.isEmpty() ? "x" : System.getenv(nomeVariavel);
            if (valor == null || valor.isBlank()) {
                ausentes.add(nomeVariavel);
            }
        }
        return ausentes;
    }
}
