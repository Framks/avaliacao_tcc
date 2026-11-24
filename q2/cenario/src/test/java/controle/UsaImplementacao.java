package controle;

import com.recurrence.core.ProviderFactory;

/** Controle negativo do IsolationTest: depende da implementação, e a regra precisa acusar. */
class UsaImplementacao {

    Class<?> implementacao() {
        return ProviderFactory.class;
    }
}
