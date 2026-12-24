package voice;

/** Turns one patient utterance into an intent. Implementations: rules (offline) and an LLM. */
public interface IntentClassifier {
    Intent classify(String utterance, Lang lang);
}
