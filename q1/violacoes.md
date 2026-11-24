# Q1: violações dos critérios do modelo canônico

## Como a verificação foi feita

Percorri os tipos públicos de `com.recurrence.contract`:
- os serviços: `PlanService`, `SubscriptionService`, `InvoiceService` e `CardService`;
- as respostas: `Plan`, `Subscription`, `Invoice`, `Payment`, `Card`, `BillingInfo`,
  `Amount`, `PlanInterval`, `PlanTrial`, `PlanReference` e `CustomerReference`;
- os pedidos: `CreatePlanRequest`, `UpdatePlanRequest`, `CreateSubscriptionRequest`,
  `UpdateSubscriptionRequest`, `CustomerRequest` e `TokenizeCardRequest`;
- os filtros: `PlanFilter`, `SubscriptionFilter`, `PaymentFilter` e `PageOptions`;
- os enums: `Currency`, `PlanIntervalType`, `PlanStatus`, `SubscriptionStatus`,
  `InvoiceStatus`, `PaymentStatus` e `PaymentMethodType`;
- a configuração e a infraestrutura: `ProviderConfig` e `RequestOptions`.

Em cada campo e operação apliquei os 5 critérios de `docs/criterios.md` e conferi o que 
os mappers, validators e services dos dois adaptadores fazem.

**Regra de contagem.** Conta como violação quando um campo, valor de enum, filtro ou
operação do contrato satisfaz uma destas condições:
- não atende a um dos 5 critérios;

Campos **de resposta** que um provedor não devolve (ficam `null`) **não** contam aqui:
- o conceito tem intenção equivalente nos dois provedores (o critério 1 é atendido no
  nível do tipo);
- `null` é documentado como ausência, o que responde à terceira pergunta;
- esses campos já são medidos como `sem_equivalente` em `fidelidade-campos.csv`, e contar
  nos dois lugares seria contagem dupla. A lista fica na seção "Candidatos analisados".

Campos **de pedido** que o consumidor preenche e que um provedor descarta contam como
violação: o dado informado não chega ao provedor e nada avisa o consumidor.

Classificações possíveis: **exceção justificada** e  **limitação**.

## Violações

### V1. `ProviderConfig.backUrl`: campo de um só provedor num tipo compartilhado
- **Critério:** 1.
- **Evidência:** `contract/config/ProviderConfig.java:57`. O Mercado Pago exige o campo na
  configuração (`mercadopago/MercadoPagoProvider.java:98`) e o envia na criação de plano
  e de assinatura (`mercadopago/mapper/MercadoPagoPlanMapper.java:45`,
  `mercadopago/mapper/MercadoPagoSubscriptionMapper.java:38`). O PagBank recusa a
  configuração com o campo preenchido (`pagbank/PagBankProvider.java:101`).
- **Classificação: exceção justificada**.
- **Justificativa:** o Mercado Pago exige `back_url` na criação de planos e assinaturas,
  e não existe forma de cumprir esse requisito sem o valor vir do integrador. O risco é
  contido na configuração: os dois provedores recusam a configuração errada antes de
  qualquer chamada, e nenhum ignora o valor em silêncio.

### V2. `CustomerRequest.name`, `taxId` e `phone`: exigidos pelo PagBank e descartados pelo Mercado Pago
- **Critério:** 1.
- **Evidência:**
  - campos em `contract/domain/request/CustomerRequest.java:22-25`;
  - o PagBank exige nome, CPF/CNPJ e telefone (`pagbank/validator/SubscriptionValidator.java:28-30`)
    e os envia (`pagbank/mapper/PagBankSubscriptionMapper.java:72-84`);
  - o Mercado Pago envia só `payer_email` (`mercadopago/mapper/MercadoPagoSubscriptionMapper.java:31-41`).
- **Classificação:** **limitação**.

### V3. `TokenizeCardRequest.holderTaxId`: exigido pelo Mercado Pago e descartado pelo PagBank
- **Critério:** 1.
- **Evidência:**
  - campo em `contract/domain/request/TokenizeCardRequest.java:27`;
  - o Mercado Pago o exige (`mercadopago/validator/CardValidator.java:17-21`) e o envia
    como `identification` (`mercadopago/mapper/MercadoPagoCardMapper.java:27-30`);
  - o PagBank não o inclui no cartão criptografado (`pagbank/mapper/PagBankCardMapper.java:20-30`).
- **Classificação:** **limitação**.

### V4. `PlanFilter.query`: significado diferente em cada provedor
- **Critério:** 2. O consumidor precisa saber qual é o provedor ativo para saber o que a
  busca procura.
- **Evidência:**
  - no PagBank vira `reference_id`, comparação com um identificador do integrador
    (`pagbank/service/PagBankPlanService.java:63`);
  - no Mercado Pago vira `q`, busca textual (`mercadopago/service/MercadoPagoPlanService.java:68`);
  - o contrato não tem `referenceId` em `CreatePlanRequest`, então um plano criado pelo
    SDK no PagBank não tem como ser encontrado por esse filtro;
- **Classificação:** **limitação**.

### V5. `SubscriptionFilter.status` aceita `OVERDUE` e `EXPIRED`, recusados no Mercado Pago
- **Critério:** 1
- **Evidência:** `mercadopago/mapper/MercadoPagoFilterMapper.java:36-47` lança
  `RecurrenceValidationException` para os dois valores.
  - `OVERDUE` não tem equivalente no Mercado Pago.
  - `EXPIRED` **tem** equivalente na leitura: `finished` vira `EXPIRED`
    (`mercadopago/mapper/CommonsMapper.java:140`). 
- **Classificação:** **limitação**.

### V6. `PaymentFilter.status` aceita `UNPAID`, recusado no Mercado Pago
- **Critério:** 1
- **Evidência:** `mercadopago/mapper/MercadoPagoFilterMapper.java:49-60`. `UNPAID` só existe
  no PagBank (`pagbank/mapper/CommonsMapper.java:190`).
- **Classificação:** **limitação**.

### V7. `PaymentFilter.createdFrom`/`createdUntil`: regras diferentes por provedor
- **Critério:** 2. O mesmo filtro é válido num provedor e recusado no outro, e o resultado
  muda de granularidade.
- **Evidência:**
  - o PagBank exige no máximo 90 dias (`pagbank/validator/PaymentFilterValidator.java:21-36`)
    e descarta a hora, enviando só a data (`pagbank/mapper/PagBankFilterMapper.java:37-40`);
  - o Mercado Pago aceita qualquer intervalo e usa data e hora
    (`mercadopago/validator/PaymentFilterValidator.java:16-25`, `mercadopago/mapper/MercadoPagoFilterMapper.java:63-66`).
- **Classificação:** **limitação**.

### V8. `InvoiceService.listPayments(pageOptions, filter)` no Mercado Pago traz pagamentos que não são de assinatura
- **Critério:** 3. A busca `/v1/payments/search` é da conta inteira, e o adaptador não
  separa os pagamentos de assinatura.
- **Evidência:** `mercadopago/service/MercadoPagoInvoiceService.java:103-123`.
- **Classificação:** **limitação**.

### V9. `InvoiceStatus` com só `UNPAID`, `PAID` e `UNKNOWN`
- **Critério:** 4.
- **Evidência:**
  - `contract/domain/enums/InvoiceStatus.java:3-7`;
  - o PagBank funde `OVERDUE` em `UNPAID` (`pagbank/mapper/CommonsMapper.java:175-182`);
  - o Mercado Pago funde `scheduled`, `recycling` e `processed` sem aprovação em `UNPAID`
    (`mercadopago/mapper/CommonsMapper.java:150-157`).
- **Classificação:** **limitação**.

### V10. `UpdateSubscriptionRequest.planId` no Mercado Pago: aceito sem efeito
- **Critério:** 3. O adaptador do Mercado Pago não consegue implementar a troca de plano
  de forma honesta, porque o provedor não a aplica.
- **Evidência:**
  - o SDK envia `preapproval_plan_id` (`mercadopago/mapper/MercadoPagoSubscriptionMapper.java:46`)
    e devolve a assinatura consultada de novo (`mercadopago/service/MercadoPagoSubscriptionService.java:98-108`);
- **Classificação:** **limitação**.

### V11. `RequestOptions.idempotencyKey`: oferecido igualmente, sem garantia nos dois provedores
- **Critério:** 3.
- **Evidência:**
  - o SDK envia `X-Idempotency-Key` igual para os dois provedores e em qualquer operação
    que receba `RequestOptions` (`core/BaseService.java:40`, `:59-61`), sem nada próprio de
    cada provedor;
  - no PagBank, `subscription().update` com cartão e plano/valor faz dois `PUT` diferentes
    com a **mesma** chave (`pagbank/service/PagBankSubscriptionService.java:104-118`);
  - no PagBank, `card().tokenize` usa a chave só no `GET /public-keys`
    (`pagbank/service/PagBankCardService.java:61-66`), já que a criptografia é local.
- **Classificação:** **limitação**.

### V12. `Currency` e `PlanIntervalType` sem valor `UNKNOWN`
- **Critério:** 4.
- **Evidência:**
  - moeda desconhecida vira `null` (`pagbank/mapper/CommonsMapper.java:55-61`,
    `mercadopago/mapper/CommonsMapper.java:62-68`);
  - unidade de intervalo desconhecida faz o intervalo inteiro virar `null`
    (`pagbank/mapper/CommonsMapper.java:77`, `mercadopago/mapper/CommonsMapper.java:85`);
  - os enums de status têm `UNKNOWN`; esses dois não (`contract/domain/enums/Currency.java`,
    `contract/domain/enums/PlanIntervalType.java`).
- **Classificação:** **limitação**.

## Resumo

| # | Local | Critério | Classificação |
|---|---|---|---|
| V1 | `ProviderConfig.backUrl` | 1 | exceção justificada |
| V2 | `CustomerRequest.name/taxId/phone` | 1 | limitação |
| V3 | `TokenizeCardRequest.holderTaxId` | 1 | limitação |
| V4 | `PlanFilter.query` | 2 | limitação |
| V5 | `SubscriptionFilter.status` (`OVERDUE`, `EXPIRED`) | 1 | limitação |
| V6 | `PaymentFilter.status` (`UNPAID`) | 1 | limitação |
| V7 | `PaymentFilter.createdFrom/createdUntil` | 2 | limitação |
| V8 | `listPayments(pageOptions, filter)` no Mercado Pago | 3 | limitação |
| V9 | `InvoiceStatus` | 4 | limitação |
| V10 | `UpdateSubscriptionRequest.planId` no Mercado Pago | 3 | limitação |
| V11 | `RequestOptions.idempotencyKey` | 3 | limitação |
| V12 | `Currency`, `PlanIntervalType` sem `UNKNOWN` | 4 | limitação |

