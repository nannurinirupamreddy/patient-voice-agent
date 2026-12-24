package voice;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Asks Gemini for the intent. Only the redacted utterance is sent.
 * Falls back to the rules classifier on any error, timeout, or unparseable answer.
 */
public final class LlmClassifier implements IntentClassifier {
    static final String PROMPT = """
        You classify one reply from a patient on a clinic's appointment reminder call.
        Answer with exactly one word: CONFIRM, RESCHEDULE, CANCEL, HUMAN, or UNCLEAR.
        CONFIRM: they will attend. RESCHEDULE: they want or accept a different time.
        CANCEL: they do not need the appointment. HUMAN: they ask for a person, or ask a question
        the reminder agent cannot answer. UNCLEAR: you cannot tell. The reply may be in Spanish.
        """;
    private static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");

    private final String apiKey;
    private final String model;
    private final IntentClassifier fallback = new RulesClassifier();
    private int llmAnswers = 0, fallbacks = 0;
    private final boolean debug = System.getenv("VOICE_DEBUG") != null;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public LlmClassifier(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public Intent classify(String utterance, Lang lang) {
        return classify(utterance, lang, "");
    }

    @Override
    public Intent classify(String utterance, Lang lang, String agentQuestion) {
        String text = PROMPT + "Agent asked: " + agentQuestion + "\nPatient replied: " + Redactor.redact(utterance);
        String body = "{\"contents\":[{\"parts\":[{\"text\":" + json(text) + "}]}],"
            + "\"generationConfig\":{\"temperature\":0,\"thinkingConfig\":{\"thinkingBudget\":0}}}";
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(
                        "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                if ((res.statusCode() == 429 || res.statusCode() >= 500) && attempt == 1) {
                    Thread.sleep(2000);
                    continue;
                }
                if (res.statusCode() != 200) return fallback(utterance, lang, "HTTP " + res.statusCode());
                java.util.Optional<Intent> got = parse(res.body());
                if (got.isEmpty()) return fallback(utterance, lang, "unparseable answer");
                llmAnswers++;
                if (debug) System.err.println("[gemini] " + got.get() + " <- " + Redactor.redact(utterance));
                return got.get();
            } catch (Exception e) {
                if (attempt == 2) return fallback(utterance, lang, e.getClass().getSimpleName());
            }
        }
        return fallback(utterance, lang, "retries used up");
    }

    private Intent fallback(String utterance, Lang lang, String why) {
        fallbacks++;
        if (debug) System.err.println("[fallback: " + why + "] " + Redactor.redact(utterance));
        return fallback.classify(utterance, lang);
    }

    public int llmAnswers() { return llmAnswers; }
    public int fallbacks() { return fallbacks; }

    static java.util.Optional<Intent> parse(String responseJson) {
        Matcher m = TEXT.matcher(responseJson);
        if (!m.find()) return java.util.Optional.empty();
        String word = m.group(1).replace("\\n", " ").trim().toUpperCase().replaceAll("[^A-Z]", "");
        try { return java.util.Optional.of(Intent.valueOf(word)); }
        catch (IllegalArgumentException e) { return java.util.Optional.empty(); }
    }

    static String json(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
