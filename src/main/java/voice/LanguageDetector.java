package voice;

import java.util.List;

/** Switches to Spanish when the caller asks for it or answers in Spanish. */
public final class LanguageDetector {
    private static final List<String> SPANISH = List.of("espanol", "spanish", "si", "no puedo", "cambiar", "cancelar",
        "gracias", "persona", "hablar", "claro", "ya no", "esta bien", "otro dia");

    private LanguageDetector() {}

    public static Lang detect(String utterance, Lang current) {
        String u = RulesClassifier.normalize(utterance);
        for (String w : SPANISH) if (u.contains(" " + w + " ")) return Lang.ES;
        return current;
    }
}
