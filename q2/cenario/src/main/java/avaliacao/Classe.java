package avaliacao;

/** Classes do protocolo (apêndice B, seção "Classes"), atribuídas por caso e por provedor. */
enum Classe {
    PORTAVEL("portavel"),
    PORTAVEL_COM_CONDICAO("portavel_com_condicao"),
    RECUSADA("recusada"),
    FALHA("falha"),
    FALHA_SILENCIOSA("falha_silenciosa"),
    NAO_EXECUTADO("nao_executado");

    private final String rotulo;

    Classe(String rotulo) {
        this.rotulo = rotulo;
    }

    String rotulo() {
        return rotulo;
    }
}
