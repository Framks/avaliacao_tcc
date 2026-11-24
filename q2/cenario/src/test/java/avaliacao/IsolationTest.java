package avaliacao;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Isolamento (protocolo, seção "Isolamento"): o cenário só pode depender do contrato e das
 * exceções da biblioteca, da plataforma Java e dele mesmo. O resultado vai para
 * {@code ../resultados/isolamento.txt}.
 */
class IsolationTest {

    static final String[] PACOTES_PERMITIDOS = {
            "avaliacao..",
            "com.recurrence.contract..",
            "com.recurrence.exception..",
            "java.."
    };

    static ArchRule regra() {
        return classes().that().resideInAPackage("avaliacao..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(PACOTES_PERMITIDOS)
                .as("o cenário depende só de com.recurrence.contract.., com.recurrence.exception.., java.. e avaliacao..");
    }

    @Test
    void cenarioDependeSoDaApiPublica() throws IOException {
        JavaClasses cenario = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("avaliacao");
        EvaluationResult resultado = regra().evaluate(cenario);
        List<String> violacoes = resultado.getFailureReport().getDetails();

        // Controle negativo: a mesma regra precisa acusar uma classe que usa a implementação.
        JavaClasses controle = new ClassFileImporter().importPackages("controle");
        List<String> violacoesControle = classes().that().resideInAPackage("controle..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(PACOTES_PERMITIDOS)
                .evaluate(controle).getFailureReport().getDetails();

        StringBuilder texto = new StringBuilder()
                .append("Isolamento do cenário da Q2 (ArchUnit)\n")
                .append("data: ").append(OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS)).append('\n')
                .append("regra: ").append(regra().getDescription()).append('\n')
                .append("classes analisadas: ").append(cenario.size()).append('\n');
        cenario.stream().map(c -> "  " + c.getName()).sorted().forEach(n -> texto.append(n).append('\n'));
        texto.append("violações: ").append(violacoes.size()).append('\n');
        violacoes.forEach(v -> texto.append("  ").append(v).append('\n'));
        texto.append("controle negativo (controle.UsaImplementacao, deve acusar): ")
                .append(violacoesControle.size()).append(" violação(ões)\n");
        violacoesControle.forEach(v -> texto.append("  ").append(v).append('\n'));

        Path saida = Path.of("..", "resultados", "isolamento.txt");
        Files.createDirectories(saida.getParent());
        Files.writeString(saida, texto, StandardCharsets.UTF_8);
        System.out.print(texto);

        assertTrue(cenario.size() > 0, "nenhuma classe do cenário foi importada");
        assertTrue(!violacoesControle.isEmpty(), "a regra não acusou o controle negativo");
        assertEquals(List.of(), violacoes);
    }
}
