package voice;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Twilio webhook server. POST /voice starts a call, POST /gather receives each speech result.
 * Sessions are keyed by CallSid and kept in a ConcurrentHashMap; requests run on a thread pool.
 */
public final class VoiceServer {
    private static final Logger LOG = Logger.getLogger("voice");
    private final Map<String, CallSession> sessions = new ConcurrentHashMap<>();
    private final IntentClassifier classifier;
    private final String publicUrl, authToken, staffNumber;

    VoiceServer(IntentClassifier classifier, String publicUrl, String authToken, String staffNumber) {
        this.classifier = classifier;
        this.publicUrl = publicUrl;
        this.authToken = authToken;
        this.staffNumber = staffNumber;
    }

    public static void main(String[] args) throws IOException {
        String key = System.getenv("GEMINI_API_KEY");
        IntentClassifier c = key == null || key.isBlank() ? new RulesClassifier()
            : new LlmClassifier(key, System.getenv().getOrDefault("GEMINI_MODEL", "gemini-2.5-flash"));
        VoiceServer vs = new VoiceServer(c, System.getenv().getOrDefault("PUBLIC_URL", "http://localhost:8080"),
            System.getenv("TWILIO_AUTH_TOKEN"), System.getenv().getOrDefault("STAFF_NUMBER", "+15555550100"));
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/voice", vs::voice);
        server.createContext("/gather", vs::gather);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        LOG.info("listening on " + port + " with " + c.getClass().getSimpleName());
    }

    void voice(HttpExchange ex) throws IOException {
        Map<String, String> p = form(ex);
        if (!authorized(ex, "/voice", p)) return;
        CallSession s = new CallSession(classifier, p.getOrDefault("Appointment", "tomorrow"));
        sessions.put(p.getOrDefault("CallSid", "local"), s);
        send(ex, 200, Twiml.respond(s.greet(), publicUrl + "/gather", staffNumber));
    }

    void gather(HttpExchange ex) throws IOException {
        Map<String, String> p = form(ex);
        if (!authorized(ex, "/gather", p)) return;
        String sid = p.getOrDefault("CallSid", "local");
        CallSession s = sessions.computeIfAbsent(sid, k -> new CallSession(classifier, "tomorrow"));
        Reply r = s.hear(p.getOrDefault("SpeechResult", ""));
        if (r.done()) {
            sessions.remove(sid);
            LOG.info("call " + sid + " -> " + s.outcome() + " (" + s.lang() + ")");
        }
        send(ex, 200, Twiml.respond(r, publicUrl + "/gather", staffNumber));
    }

    private boolean authorized(HttpExchange ex, String path, Map<String, String> p) throws IOException {
        if (authToken == null) return true; // local testing without Twilio
        if (TwilioSignature.valid(authToken, publicUrl + path, p, ex.getRequestHeaders().getFirst("X-Twilio-Signature"))) return true;
        send(ex, 403, "forbidden");
        return false;
    }

    static Map<String, String> form(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> out = new HashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) continue;
            String[] kv = pair.split("=", 2);
            out.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return out;
    }

    private static void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", code == 200 ? "application/xml" : "text/plain");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }
}
