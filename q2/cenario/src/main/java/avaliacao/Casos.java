package avaliacao;

import com.recurrence.contract.Recurrence;
import com.recurrence.contract.domain.Invoice;
import com.recurrence.contract.domain.Payment;
import com.recurrence.contract.domain.Plan;
import com.recurrence.contract.domain.Subscription;
import com.recurrence.contract.domain.commons.BillingInfo;
import com.recurrence.contract.domain.commons.Card;
import com.recurrence.contract.domain.commons.Phone;
import com.recurrence.contract.domain.enums.PaymentMethodType;
import com.recurrence.contract.domain.enums.PaymentStatus;
import com.recurrence.contract.domain.enums.PlanStatus;
import com.recurrence.contract.domain.enums.SubscriptionStatus;
import com.recurrence.contract.domain.request.CreatePlanRequest;
import com.recurrence.contract.domain.request.CreateSubscriptionRequest;
import com.recurrence.contract.domain.request.CustomerRequest;
import com.recurrence.contract.domain.request.TokenizeCardRequest;
import com.recurrence.contract.domain.request.UpdatePlanRequest;
import com.recurrence.contract.domain.request.UpdateSubscriptionRequest;
import com.recurrence.contract.filters.PaymentFilter;
import com.recurrence.contract.filters.PlanFilter;
import com.recurrence.contract.filters.SubscriptionFilter;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Predicate;

/**
 * Os 24 casos da Q2, na ordem do protocolo: 1 a 13, 18 a 24 e 14 a 17. O mesmo código roda nos
 * dois provedores; o que muda é só a configuração ({@code RECURRENCE_PROVIDER}) e os
 * {@link Fixtures} do sandbox.
 */
final class Casos {

    @FunctionalInterface
    interface Acao {
        Object executar(Recurrence recurrence, Contexto contexto) throws Exception;
    }

    @FunctionalInterface
    interface Guardar {
        void guardar(Object resultado, Contexto contexto);
    }

    /**
     * @param requer     chaves do {@link Contexto} sem as quais o caso não é executado
     * @param comEspera  consulta de novo até atender ao oráculo (casos 18 a 20)
     * @param pronto     além do oráculo, o que a espera aguarda (ex.: a fatura já ter id)
     */
    record Caso(int numero, String operacao, List<String> requer, Acao acao,
                boolean comEspera, Predicate<Object> pronto, Guardar guardar) {
    }

    private Casos() {
    }

    static List<Caso> lista(Fixtures fixtures) {
        return List.of(
                // ---------------- planos ----------------
                caso(1, "plan.create", List.of(Contexto.DADOS),
                        (r, c) -> r.plan().create(CreatePlanRequest.builder()
                                .name(c.<Dados>get(Contexto.DADOS).planoNome())
                                .amount(Dados.PLANO_VALOR.value(), Dados.PLANO_VALOR.currency())
                                .interval(Dados.PLANO_INTERVALO.type(), Dados.PLANO_INTERVALO.frequency())
                                .paymentMethods(List.of(PaymentMethodType.CREDIT_CARD))
                                .build()),
                        (resultado, c) -> guardarComId(c, Contexto.PLANO, (Plan) resultado, ((Plan) resultado).getId())),
                caso(2, "plan.get", List.of(Contexto.PLANO),
                        (r, c) -> r.plan().get(planoId(c))),
                caso(3, "plan.list", List.of(),
                        (r, c) -> r.plan().list(Dados.PRIMEIRA_PAGINA)),
                caso(4, "plan.list (filtro status)", List.of(),
                        (r, c) -> r.plan().list(Dados.PRIMEIRA_PAGINA,
                                PlanFilter.builder().status(PlanStatus.ACTIVE).build())),
                caso(5, "plan.update", List.of(Contexto.PLANO),
                        (r, c) -> r.plan().update(planoId(c), UpdatePlanRequest.builder()
                                .name(c.<Dados>get(Contexto.DADOS).planoNomeNovo())
                                .amount(Dados.PLANO_VALOR_NOVO.value(), Dados.PLANO_VALOR_NOVO.currency())
                                .build()),
                        (resultado, c) -> c.put(Contexto.PLANO_ATUALIZADO, resultado)),
                caso(6, "plan.deactivate", List.of(Contexto.PLANO),
                        (r, c) -> {
                            r.plan().deactivate(planoId(c));
                            return r.plan().get(planoId(c));
                        }),
                caso(7, "plan.activate", List.of(Contexto.PLANO),
                        (r, c) -> {
                            r.plan().activate(planoId(c));
                            return r.plan().get(planoId(c));
                        }),

                // ---------------- cartão ----------------
                caso(8, "card.tokenize", List.of(),
                        (r, c) -> r.card().tokenize(TokenizeCardRequest.builder()
                                .number(fixtures.get("cartao.numero"))
                                .securityCode(fixtures.get("cartao.cvv"))
                                .expMonth(fixtures.getInt("cartao.validade.mes"))
                                .expYear(fixtures.getInt("cartao.validade.ano"))
                                .holderName(fixtures.get("cartao.titular"))
                                .holderTaxId(fixtures.get("cartao.titular.cpf"))
                                .build()),
                        (resultado, c) -> c.put(Contexto.CARTAO, resultado)),

                // ---------------- assinaturas (antes das faturas) ----------------
                caso(9, "subscription.create", List.of(Contexto.PLANO, Contexto.CARTAO),
                        (r, c) -> {
                            String referencia = c.<Dados>get(Contexto.DADOS).referencia();
                            c.put(Contexto.REFERENCIA, referencia);
                            return r.subscription().create(CreateSubscriptionRequest.builder()
                                    .planId(planoId(c))
                                    .referenceId(referencia)
                                    .customer(CustomerRequest.builder()
                                            .name(Dados.ASSINANTE_NOME)
                                            // o e-mail do comprador de teste, quando o sandbox exige um
                                            .email(fixtures.getOrDefault("assinante.email",
                                                    c.<Dados>get(Contexto.DADOS).assinanteEmail()))
                                            .taxId(c.<Dados>get(Contexto.DADOS).assinanteCpf)
                                            .phone(Phone.builder()
                                                    .country(Dados.TELEFONE_PAIS)
                                                    .area(Dados.TELEFONE_AREA)
                                                    .number(Dados.TELEFONE_NUMERO)
                                                    .build())
                                            .build())
                                    .paymentMethod(BillingInfo.builder()
                                            .type(PaymentMethodType.CREDIT_CARD)
                                            .card(c.<Card>get(Contexto.CARTAO))
                                            .build())
                                    .build());
                        },
                        (resultado, c) -> guardarComId(c, Contexto.ASSINATURA, resultado, ((Subscription) resultado).getId())),
                caso(10, "subscription.get", List.of(Contexto.ASSINATURA, Contexto.PLANO_ATUALIZADO),
                        (r, c) -> r.subscription().get(assinaturaId(c)),
                        (resultado, c) -> c.put(Contexto.ASSINATURA_CONSULTADA, resultado)),
                caso(11, "subscription.list", List.of(),
                        (r, c) -> r.subscription().list(Dados.PRIMEIRA_PAGINA)),
                caso(12, "subscription.list (filtro reference)", List.of(Contexto.ASSINATURA),
                        (r, c) -> r.subscription().list(Dados.PRIMEIRA_PAGINA,
                                SubscriptionFilter.builder().referenceId(c.get(Contexto.REFERENCIA)).build())),
                caso(13, "subscription.list (filtro status)", List.of(),
                        (r, c) -> r.subscription().list(Dados.PRIMEIRA_PAGINA,
                                SubscriptionFilter.builder().status(SubscriptionStatus.ACTIVE).build())),

                // ---------------- faturas e pagamentos ----------------
                comEspera(18, "invoice.listInvoiceBySubscription", List.of(Contexto.ASSINATURA),
                        (r, c) -> r.invoice().listInvoiceBySubscription(assinaturaId(c), Dados.PRIMEIRA_PAGINA),
                        resultado -> primeiro(resultado) instanceof Invoice fatura && fatura.getId() != null,
                        (resultado, c) -> {
                            Object fatura = primeiro(resultado);
                            if (fatura instanceof Invoice listada) {
                                guardarComId(c, Contexto.FATURA_LISTADA, listada, listada.getId());
                            }
                        }),
                comEspera(19, "invoice.getInvoice", List.of(Contexto.FATURA_LISTADA, Contexto.ASSINATURA_CONSULTADA),
                        (r, c) -> r.invoice().getInvoice(c.<Invoice>get(Contexto.FATURA_LISTADA).getId()),
                        resultado -> true,
                        (resultado, c) -> c.put(Contexto.FATURA, resultado)),
                comEspera(20, "invoice.listPayments (da fatura)", List.of(Contexto.FATURA),
                        (r, c) -> r.invoice().listPayments(c.<Invoice>get(Contexto.FATURA).getId()),
                        resultado -> primeiro(resultado) instanceof Payment pagamento && pagamento.getId() != null,
                        (resultado, c) -> {
                            Object pagamento = primeiro(resultado);
                            if (pagamento instanceof Payment primeiro) {
                                guardarComId(c, Contexto.PAGAMENTO_DA_FATURA, primeiro, primeiro.getId());
                            }
                        }),
                caso(21, "invoice.getPayment", List.of(Contexto.PAGAMENTO_DA_FATURA, Contexto.FATURA),
                        (r, c) -> r.invoice().getPayment(c.<Payment>get(Contexto.PAGAMENTO_DA_FATURA).getId()),
                        (resultado, c) -> c.put(Contexto.PAGAMENTO, resultado)),
                caso(22, "invoice.listPayments (geral)", List.of(),
                        (r, c) -> r.invoice().listPayments(Dados.PRIMEIRA_PAGINA)),
                caso(23, "invoice.listPayments (intervalo de datas)", List.of(Contexto.PAGAMENTO),
                        (r, c) -> {
                            OffsetDateTime ate = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
                            OffsetDateTime de = ate.minus(Dados.INTERVALO_PAGAMENTOS);
                            c.put(Contexto.INTERVALO_DE, de);
                            c.put(Contexto.INTERVALO_ATE, ate);
                            return r.invoice().listPayments(Dados.PRIMEIRA_PAGINA,
                                    PaymentFilter.builder().createdFrom(de).createdUntil(ate).build());
                        }),
                caso(24, "invoice.listPayments (filtro status)", List.of(),
                        (r, c) -> r.invoice().listPayments(Dados.PRIMEIRA_PAGINA,
                                PaymentFilter.builder().status(PaymentStatus.APPROVED).build())),

                // ---------------- assinaturas (depois das faturas) ----------------
                caso(14, "subscription.update (valor)", List.of(Contexto.ASSINATURA, Contexto.PLANO),
                        (r, c) -> r.subscription().update(assinaturaId(c), UpdateSubscriptionRequest.builder()
                                .amount(Dados.ASSINATURA_VALOR_NOVO.value(), Dados.ASSINATURA_VALOR_NOVO.currency())
                                .build())),
                caso(15, "subscription.suspend", List.of(Contexto.ASSINATURA),
                        (r, c) -> {
                            r.subscription().suspend(assinaturaId(c));
                            return r.subscription().get(assinaturaId(c));
                        }),
                caso(16, "subscription.activate", List.of(Contexto.ASSINATURA),
                        (r, c) -> {
                            r.subscription().activate(assinaturaId(c));
                            return r.subscription().get(assinaturaId(c));
                        }),
                caso(17, "subscription.cancel", List.of(Contexto.ASSINATURA),
                        (r, c) -> {
                            r.subscription().cancel(assinaturaId(c));
                            return r.subscription().get(assinaturaId(c));
                        })
        );
    }

    // ---------------- apoio ----------------

    private static Caso caso(int numero, String operacao, List<String> requer, Acao acao) {
        return caso(numero, operacao, requer, acao, (resultado, contexto) -> { });
    }

    private static Caso caso(int numero, String operacao, List<String> requer, Acao acao, Guardar guardar) {
        return new Caso(numero, operacao, requer, acao, false, resultado -> true, guardar);
    }

    private static Caso comEspera(int numero, String operacao, List<String> requer, Acao acao,
                                  Predicate<Object> pronto, Guardar guardar) {
        return new Caso(numero, operacao, requer, acao, true, pronto, guardar);
    }

    /** Guarda o objeto só se ele tiver id: sem id, os casos seguintes não têm como usá-lo. */
    private static void guardarComId(Contexto contexto, String chave, Object valor, String id) {
        if (id != null && !id.isBlank()) {
            contexto.put(chave, valor);
        }
    }

    private static String planoId(Contexto contexto) {
        return contexto.<Plan>get(Contexto.PLANO).getId();
    }

    private static String assinaturaId(Contexto contexto) {
        return contexto.<Subscription>get(Contexto.ASSINATURA).getId();
    }

    private static Object primeiro(Object pagina) {
        List<?> itens = Verificacao.itens(pagina);
        return itens.isEmpty() ? null : itens.get(0);
    }
}
