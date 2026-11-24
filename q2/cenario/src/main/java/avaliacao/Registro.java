package avaliacao;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Registro CSV de uma execução (protocolo, seção "Formato do registro"), uma linha por caso.
 * Nada que identifique credencial, cartão ou CPF é gravado: os textos livres passam por
 * {@link #higienizar(String)}.
 */
final class Registro implements AutoCloseable {

    static final List<String> COLUNAS = List.of(
            "data", "execucao", "provedor", "versao_sdk", "caso", "operacao", "classe",
            "excecao", "campos", "tentativas", "tempo_ms", "observacao");

    record Linha(String data, int execucao, String provedor, String versaoSdk, int caso, String operacao,
                 Classe classe, String excecao, String campos, int tentativas, long tempoMs, String observacao) {

        List<String> valores() {
            return List.of(data, String.valueOf(execucao), provedor, versaoSdk, String.valueOf(caso), operacao,
                    classe.rotulo(), excecao, campos, String.valueOf(tentativas), String.valueOf(tempoMs), observacao);
        }
    }

    // 11 ou mais dígitos seguidos (CPF, número de cartão) e formatos de token conhecidos.
    private static final Pattern DIGITOS_LONGOS = Pattern.compile("\\d[\\d .-]{9,}\\d");
    private static final Pattern TOKEN = Pattern.compile("(?i)(bearer\\s+\\S+|APP_USR-\\S+|TEST-\\S+)");

    private final BufferedWriter writer;

    Registro(Path arquivo) throws IOException {
        Files.createDirectories(arquivo.getParent());
        this.writer = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        escrever(COLUNAS);
    }

    void gravar(Linha linha) throws IOException {
        escrever(linha.valores());
    }

    private void escrever(List<String> valores) throws IOException {
        writer.write(valores.stream().map(Registro::csv).collect(Collectors.joining(",")));
        writer.newLine();
        writer.flush();
    }

    private static String csv(String valor) {
        String texto = valor == null ? "" : valor;
        boolean precisaAspas = Stream.of(",", "\"", "\n", "\r").anyMatch(texto::contains);
        return precisaAspas ? "\"" + texto.replace("\"", "\"\"") + "\"" : texto;
    }

    /**
     * Mascara sequências longas de dígitos (CPF, número de cartão) e tokens, tira quebras de
     * linha e limita o tamanho. Ids de recursos do sandbox costumam ser alfanuméricos e passam.
     */
    static String higienizar(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = TOKEN.matcher(texto).replaceAll("[token]");
        limpo = DIGITOS_LONGOS.matcher(limpo).replaceAll("[mascarado]");
        limpo = limpo.replaceAll("\\s+", " ").trim();
        return limpo.length() > 400 ? limpo.substring(0, 400) + "..." : limpo;
    }

    @Override
    public void close() throws IOException {
        writer.close();
    }
}
