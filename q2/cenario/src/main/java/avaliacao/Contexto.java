package avaliacao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Valores produzidos por um caso e consumidos pelos seguintes (ids, objetos devolvidos e
 * entradas geradas na execução). Um caso cuja dependência não está aqui é registrado como
 * não executado.
 */
final class Contexto {

    static final String DADOS = "dados";                     // Dados da execução
    static final String PLANO = "plano";                     // Plan do caso 1
    static final String PLANO_ATUALIZADO = "plano_atualizado"; // Plan do caso 5
    static final String CARTAO = "cartao";                   // Card do caso 8
    static final String REFERENCIA = "referencia";           // referenceId enviado no caso 9
    static final String ASSINATURA = "assinatura";           // Subscription do caso 9
    static final String ASSINATURA_CONSULTADA = "assinatura_consultada"; // Subscription do caso 10
    static final String FATURA_LISTADA = "fatura_listada";   // primeira Invoice do caso 18
    static final String FATURA = "fatura";                   // Invoice do caso 19
    static final String PAGAMENTO_DA_FATURA = "pagamento_da_fatura"; // primeiro Payment do caso 20
    static final String PAGAMENTO = "pagamento";             // Payment do caso 21
    static final String INTERVALO_DE = "intervalo_de";       // createdFrom do caso 23
    static final String INTERVALO_ATE = "intervalo_ate";     // createdUntil do caso 23

    private final Map<String, Object> valores = new HashMap<>();

    void put(String chave, Object valor) {
        if (valor != null) {
            valores.put(chave, valor);
        }
    }

    @SuppressWarnings("unchecked")
    <T> T get(String chave) {
        return (T) valores.get(chave);
    }

    List<String> ausentes(List<String> chaves) {
        return chaves.stream().filter(chave -> !valores.containsKey(chave)).toList();
    }
}
