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
        You classify one reply from a patient on an appointment reminder call.
        Answer with exactly one word: CONFIRM, RESCHEDULE, CANCEL, HUMAN, or UNCLEAR.
        HUMAN means they want a person. UNCLEAR means you cannot tell. The reply may be in Spanish.
        Reply: """;
    private static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"([^\"]*)\"");

    private final String apiKey;
    private final String model;
    private final IntentClassifier fallback = new RulesClassifier();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public LlmClassifier(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public Intent classify(String utterance, Lang lang) {
        try {
            String body = "{\"contents\":[{\"parts\":[{\"text\":" + json(PROMPT + Redactor.redact(utterance)) + "}]}]}";
            HttpRequest req = HttpRequest.newBuilder(URI.create(
                    "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .timeout(Duration.ofSeconds(4))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return fallback.classify(utterance, lang);
            return parse(res.body()).orElseGet(() -> fallback.classify(utterance, lang));
        } catch (Exception e) {
            return fallback.classify(utterance, lang);
        }
    }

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
