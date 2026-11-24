package avaliacao;

import com.recurrence.contract.domain.Invoice;
import com.recurrence.contract.domain.Payment;
import com.recurrence.contract.domain.Plan;
import com.recurrence.contract.domain.Subscription;
import com.recurrence.contract.domain.commons.Card;
import com.recurrence.contract.domain.enums.InvoiceStatus;
import com.recurrence.contract.domain.enums.PaymentStatus;
import com.recurrence.contract.domain.enums.PlanStatus;
import com.recurrence.contract.domain.enums.SubscriptionStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static avaliacao.Verificacao.aoMenosUmItem;
import static avaliacao.Verificacao.contem;
import static avaliacao.Verificacao.igual;
import static avaliacao.Verificacao.informativa;
import static avaliacao.Verificacao.noMaximo;
import static avaliacao.Verificacao.preenchido;
import static avaliacao.Verificacao.todos;
import static avaliacao.Verificacao.todosIguais;
import static avaliacao.Verificacao.todosPreenchidos;

/**
 * Oráculo da Q2 como tabela: caso → campos verificados (apêndice B, tabela dos casos).
 *
 * <p>Nos casos sem retorno (6, 7, 15, 16 e 17), o resultado avaliado é a consulta feita logo
 * depois da operação. Todos os casos exigem também que a operação termine sem exceção, o que é
 * tratado na classificação.</p>
 */
final class Oraculo {

    private Oraculo() {
    }

    static final Map<Integer, List<Verificacao>> TABELA = Map.ofEntries(
            // ---------------- planos ----------------
            Map.entry(1, List.of(
                    preenchido("id", (Plan p) -> p.getId()),
                    igual("name", (Plan p) -> p.getName(), c -> c.<Dados>get(Contexto.DADOS).planoNome()),
                    igual("amount", (Plan p) -> p.getAmount(), Dados.PLANO_VALOR),
                    igual("interval", (Plan p) -> p.getInterval(), Dados.PLANO_INTERVALO),
                    igual("status", (Plan p) -> p.getStatus(), PlanStatus.ACTIVE))),
            Map.entry(2, List.of(
                    igual("name", (Plan p) -> p.getName(), c -> c.<Plan>get(Contexto.PLANO).getName()),
                    igual("amount", (Plan p) -> p.getAmount(), c -> c.<Plan>get(Contexto.PLANO).getAmount()),
                    igual("interval", (Plan p) -> p.getInterval(), c -> c.<Plan>get(Contexto.PLANO).getInterval()),
                    igual("status", (Plan p) -> p.getStatus(), c -> c.<Plan>get(Contexto.PLANO).getStatus()))),
            Map.entry(3, List.of(
                    todosPreenchidos("id", (Plan p) -> p.getId()),
                    todosPreenchidos("status", (Plan p) -> p.getStatus()),
                    noMaximo(Dados.TAMANHO_PAGINA))),
            Map.entry(4, List.of(
                    todosIguais("status", (Plan p) -> p.getStatus(), PlanStatus.ACTIVE))),
            Map.entry(5, List.of(
                    igual("name", (Plan p) -> p.getName(), c -> c.<Dados>get(Contexto.DADOS).planoNomeNovo()),
                    igual("amount", (Plan p) -> p.getAmount(), Dados.PLANO_VALOR_NOVO),
                    igual("interval", (Plan p) -> p.getInterval(), c -> c.<Plan>get(Contexto.PLANO).getInterval()))),
            Map.entry(6, List.of(
                    igual("status", (Plan p) -> p.getStatus(), PlanStatus.INACTIVE))),
            Map.entry(7, List.of(
                    igual("status", (Plan p) -> p.getStatus(), PlanStatus.ACTIVE))),

            // ---------------- cartão ----------------
            Map.entry(8, List.of(
                    preenchido("token", (Card card) -> card.getToken()))),

            // ---------------- assinaturas ----------------
            Map.entry(9, List.of(
                    preenchido("id", (Subscription s) -> s.getId()),
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.ACTIVE),
                    igual("plan.id", (Subscription s) -> s.getPlan().id(), c -> c.<Plan>get(Contexto.PLANO).getId()),
                    igual("referenceId", (Subscription s) -> s.getReferenceId(), c -> c.get(Contexto.REFERENCIA)))),
            Map.entry(10, List.of(
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.ACTIVE),
                    igual("plan.id", (Subscription s) -> s.getPlan().id(),
                            c -> c.<Subscription>get(Contexto.ASSINATURA).getPlan().id()),
                    igual("referenceId", (Subscription s) -> s.getReferenceId(),
                            c -> c.<Subscription>get(Contexto.ASSINATURA).getReferenceId()),
                    igual("amount", (Subscription s) -> s.getAmount(),
                            c -> c.<Plan>get(Contexto.PLANO_ATUALIZADO).getAmount()))),
            Map.entry(11, List.of(
                    todosPreenchidos("id", (Subscription s) -> s.getId()),
                    todosPreenchidos("status", (Subscription s) -> s.getStatus()),
                    noMaximo(Dados.TAMANHO_PAGINA))),
            Map.entry(12, List.of(
                    contem("id", (Subscription s) -> s.getId(), c -> c.<Subscription>get(Contexto.ASSINATURA).getId()),
                    todosIguais("referenceId", (Subscription s) -> s.getReferenceId(), c -> c.get(Contexto.REFERENCIA)))),
            Map.entry(13, List.of(
                    todosIguais("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.ACTIVE))),
            Map.entry(14, List.of(
                    igual("amount", (Subscription s) -> s.getAmount(), Dados.ASSINATURA_VALOR_NOVO),
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.ACTIVE),
                    igual("plan.id", (Subscription s) -> s.getPlan().id(), c -> c.<Plan>get(Contexto.PLANO).getId()))),
            Map.entry(15, List.of(
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.SUSPENDED))),
            Map.entry(16, List.of(
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.ACTIVE))),
            Map.entry(17, List.of(
                    igual("status", (Subscription s) -> s.getStatus(), SubscriptionStatus.CANCELED))),

            // ---------------- faturas e pagamentos ----------------
            Map.entry(18, List.of(
                    aoMenosUmItem(),
                    todosIguais("subscriptionId", (Invoice i) -> i.getSubscriptionId(),
                            c -> c.<Subscription>get(Contexto.ASSINATURA).getId()))),
            Map.entry(19, List.of(
                    igual("status", (Invoice i) -> i.getStatus(), InvoiceStatus.PAID),
                    igual("amount", (Invoice i) -> i.getAmount(),
                            c -> c.<Subscription>get(Contexto.ASSINATURA_CONSULTADA).getAmount()))),
            Map.entry(20, List.of(
                    aoMenosUmItem(),
                    igual("primeiro.status", (Object pagina) -> ((Payment) Verificacao.itens(pagina).get(0)).getStatus(),
                            PaymentStatus.APPROVED))),
            Map.entry(21, List.of(
                    igual("status", (Payment p) -> p.getStatus(), PaymentStatus.APPROVED),
                    igual("amount", (Payment p) -> p.getAmount(), c -> c.<Invoice>get(Contexto.FATURA).getAmount()))),
            Map.entry(22, List.of(
                    todosPreenchidos("id", (Payment p) -> p.getId()),
                    todosPreenchidos("status", (Payment p) -> p.getStatus()),
                    todosPreenchidos("amount", (Payment p) -> p.getAmount()),
                    informativa(contem("pagamento21", (Payment p) -> p.getId(),
                            c -> c.<Payment>get(Contexto.PAGAMENTO).getId())))),
            Map.entry(23, List.of(
                    todos("createdAt", (Payment p) -> p.getCreatedAt(),
                            c -> "[" + c.get(Contexto.INTERVALO_DE) + ", " + c.get(Contexto.INTERVALO_ATE) + "]",
                            (criado, intervalo) -> criado instanceof OffsetDateTime data
                                    && dentroDoIntervalo(data, intervalo.toString())),
                    contem("pagamento21", (Payment p) -> p.getId(), c -> c.<Payment>get(Contexto.PAGAMENTO).getId()))),
            Map.entry(24, List.of(
                    todosIguais("status", (Payment p) -> p.getStatus(), PaymentStatus.APPROVED)))
    );

    /** O intervalo vem formatado como "[de, ate]" (ISO-8601) para também aparecer no registro. */
    private static boolean dentroDoIntervalo(OffsetDateTime data, String intervalo) {
        String[] limites = intervalo.substring(1, intervalo.length() - 1).split(", ");
        OffsetDateTime de = OffsetDateTime.parse(limites[0]);
        OffsetDateTime ate = OffsetDateTime.parse(limites[1]);
        return !data.isBefore(de) && !data.isAfter(ate);
    }
}
