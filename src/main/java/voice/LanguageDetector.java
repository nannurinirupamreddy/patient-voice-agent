package voice;

import java.util.Set;

/**
 * Switches to Spanish when the caller asks for it or answers in Spanish.
 * Counts common Spanish function words and call vocabulary instead of matching whole phrases,
 * so replies like "Tengo trabajo mañana" switch even without a call keyword.
 */
public final class LanguageDetector {
    private static final Set<String> SPANISH = Set.of(
        "espanol", "spanish", "si", "no", "el", "la", "los", "las", "de", "que", "en", "por", "favor", "gracias",
        "tengo", "manana", "hoy", "puedo", "quiero", "cambiar", "cancelar", "cancele", "cita", "prueba", "otro", "otra",
        "dia", "ya", "mi", "lo", "voy", "ir", "hablar", "persona", "claro", "esta", "bien", "ahi", "nos", "vemos",
        "lugar", "trabajo", "martes", "jueves", "primero", "segundo", "estare", "necesito", "se", "eh");
    private static final Set<String> ENGLISH_ONLY = Set.of("the", "i", "i'm", "my", "is", "it", "to", "you", "can",
        "yes", "please", "what", "that", "this", "do", "be", "at", "if", "and", "of", "for", "on", "we", "a", "an",
        "call", "good", "sounds", "will", "not", "need", "want", "have", "just", "anything", "who", "how", "with");

    private LanguageDetector() {}

    public static Lang detect(String utterance, Lang current) {
        String[] words = RulesClassifier.normalize(utterance).trim().split(" ");
        int es = 0, en = 0;
        for (String w : words) {
            if (w.equals("espanol") || w.equals("spanish")) return Lang.ES;
            if (SPANISH.contains(w) && !w.equals("no")) es++;
            if (ENGLISH_ONLY.contains(w)) en++;
        }
        if (es >= 1 && es > en) return Lang.ES;
        if (en >= 2 && en > es) return Lang.EN;
        return current;
    }
}
