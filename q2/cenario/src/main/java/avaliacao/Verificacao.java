package avaliacao;

import com.recurrence.contract.domain.commons.Amount;
import com.recurrence.contract.domain.commons.PlanInterval;
import com.recurrence.contract.infra.PageResponse;

import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * Uma linha do oráculo: compara um campo do resultado com o valor esperado e devolve o
 * {@link Campo} que vai para a coluna {@code campos} do registro.
 */
@FunctionalInterface
interface Verificacao {

    Campo avaliar(Object resultado, Contexto contexto);

    /** Campo comparado. Um campo informativo é registrado, mas não entra na classificação. */
    record Campo(String nome, String esperado, String obtido, boolean ok, boolean informativo) {

        String formatado() {
            return (informativo ? "info:" : "") + nome + "=" + esperado + "|" + obtido;
        }
    }

    // ---------------- fábricas usadas na tabela do oráculo ----------------

    /** O campo obtido é igual ao esperado, calculado a partir do contexto. */
    @SuppressWarnings("unchecked")
    static <T> Verificacao igual(String nome, Function<T, Object> obtido, Function<Contexto, Object> esperado) {
        return (resultado, contexto) -> {
            Object valorEsperado = ler(contexto, esperado);
            Object valorObtido = ler((T) resultado, obtido);
            return new Campo(nome, formatar(valorEsperado), formatar(valorObtido),
                    valorEsperado != null && Objects.equals(valorEsperado, valorObtido), false);
        };
    }

    /** O campo obtido é igual a uma constante. */
    static <T> Verificacao igual(String nome, Function<T, Object> obtido, Object esperado) {
        return igual(nome, obtido, contexto -> esperado);
    }

    /** O campo está preenchido. O valor não é registrado (pode ser um token). */
    @SuppressWarnings("unchecked")
    static <T> Verificacao preenchido(String nome, Function<T, Object> obtido) {
        return (resultado, contexto) -> {
            Object valor = ler((T) resultado, obtido);
            boolean ok = valor != null && !valor.toString().isBlank();
            return new Campo(nome, "preenchido", ok ? "preenchido" : "vazio", ok, false);
        };
    }

    /** A página tem ao menos um item. */
    static Verificacao aoMenosUmItem() {
        return (resultado, contexto) -> {
            int total = itens(resultado).size();
            return new Campo("itens", ">=1", String.valueOf(total), total >= 1, false);
        };
    }

    /** A página não tem mais itens do que o tamanho pedido. */
    static Verificacao noMaximo(int tamanhoPagina) {
        return (resultado, contexto) -> {
            int total = itens(resultado).size();
            return new Campo("itens", "<=" + tamanhoPagina, String.valueOf(total), total <= tamanhoPagina, false);
        };
    }

    /** Todos os itens da página atendem à condição; o obtido é "atendem/total". */
    @SuppressWarnings("unchecked")
    static <T> Verificacao todos(String nome, Function<T, Object> campoDoItem,
                                 Function<Contexto, Object> esperado, BiPredicate<Object, Object> condicao) {
        return (resultado, contexto) -> {
            List<?> itens = itens(resultado);
            Object valorEsperado = ler(contexto, esperado);
            long atendem = itens.stream()
                    .filter(item -> condicao.test(ler((T) item, campoDoItem), valorEsperado))
                    .count();
            return new Campo("todos." + nome, formatar(valorEsperado), atendem + "/" + itens.size(),
                    atendem == itens.size(), false);
        };
    }

    static <T> Verificacao todosIguais(String nome, Function<T, Object> campoDoItem, Function<Contexto, Object> esperado) {
        return todos(nome, campoDoItem, esperado, Objects::equals);
    }

    static <T> Verificacao todosIguais(String nome, Function<T, Object> campoDoItem, Object esperado) {
        return todosIguais(nome, campoDoItem, contexto -> esperado);
    }

    static <T> Verificacao todosPreenchidos(String nome, Function<T, Object> campoDoItem) {
        return todos(nome, campoDoItem, contexto -> "preenchido", (valor, esperado) -> valor != null);
    }

    /** O item com o id esperado está na página. */
    @SuppressWarnings("unchecked")
    static <T> Verificacao contem(String nome, Function<T, Object> idDoItem, Function<Contexto, Object> idEsperado) {
        return (resultado, contexto) -> {
            Object esperado = ler(contexto, idEsperado);
            boolean presente = esperado != null && itens(resultado).stream()
                    .anyMatch(item -> esperado.equals(ler((T) item, idDoItem)));
            return new Campo("contem." + nome, formatar(esperado), presente ? "presente" : "ausente", presente, false);
        };
    }

    /** Registra o resultado de outra verificação sem que ela conte na classificação. */
    static Verificacao informativa(Verificacao verificacao) {
        return (resultado, contexto) -> {
            Campo campo = verificacao.avaliar(resultado, contexto);
            return new Campo(campo.nome(), campo.esperado(), campo.obtido(), true, true);
        };
    }

    // ---------------- apoio ----------------

    static List<?> itens(Object resultado) {
        if (resultado instanceof PageResponse<?> pagina && pagina.getData() != null) {
            return pagina.getData();
        }
        return List.of();
    }

    /** Lê um campo sem deixar um {@code null} no caminho virar exceção do cenário. */
    private static <T> Object ler(T origem, Function<T, Object> leitor) {
        try {
            return origem == null ? null : leitor.apply(origem);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static String formatar(Object valor) {
        if (valor instanceof Amount amount) {
            return amount.value() + " " + amount.currency();
        }
        if (valor instanceof PlanInterval interval) {
            return interval.type() + "/" + interval.frequency();
        }
        return String.valueOf(valor);
    }
}
