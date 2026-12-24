package voice;

/** Turns one patient utterance into an intent. Implementations: rules (offline) and an LLM. */
public interface IntentClassifier {
    Intent classify(String utterance, Lang lang);

    /** Same, but told what the agent just asked, so replies like "not tomorrow" make sense. */
    default Intent classify(String utterance, Lang lang, String agentQuestion) {
        return classify(utterance, lang);
    }
}
