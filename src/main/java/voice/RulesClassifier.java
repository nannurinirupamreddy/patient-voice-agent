package voice;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Keyword classifier in English and Spanish. Checks the most important intents first. */
public final class RulesClassifier implements IntentClassifier {
    private static final List<String> HUMAN = List.of("person", "human", "nurse", "doctor", "someone", "representative",
        "staff", "operator", "persona", "enfermera", "doctora", "alguien", "hablar con");
    private static final List<String> CANCEL = List.of("cancel", "don't need", "do not need", "not coming", "cancelar",
        "ya no", "no voy a ir");
    private static final List<String> RESCHEDULE = List.of("reschedule", "different day", "another day", "another time",
        "can't make", "cannot make", "later", "move it", "change", "cambiar", "otro dia", "otra hora", "no puedo");
    private static final List<String> CONFIRM = List.of("yes", "yeah", "yep", "confirm", "i'll be there", "i will be there",
        "sounds good", "that works", "si", "claro", "confirmo", "ahi estare", "esta bien");

    @Override
    public Intent classify(String utterance, Lang lang) {
        String u = normalize(utterance);
        if (u.isBlank()) return Intent.UNCLEAR;
        if (any(u, HUMAN)) return Intent.HUMAN;
        if (any(u, CANCEL)) return Intent.CANCEL;
        if (any(u, RESCHEDULE)) return Intent.RESCHEDULE;
        if (any(u, CONFIRM)) return Intent.CONFIRM;
        return Intent.UNCLEAR;
    }

    static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return " " + n.replaceAll("[^a-z0-9' ]", " ").replaceAll("\\s+", " ").trim() + " ";
    }

    private static boolean any(String u, List<String> words) {
        for (String w : words) if (u.contains(" " + w + " ") || u.contains(" " + w + "'")) return true;
        return false;
    }
}
