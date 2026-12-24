package voice;

import java.util.HashMap;
import java.util.Map;

/** Dependency-free tests: run with `java -cp out voice.AllTests`. Exits 1 on any failure. */
public final class AllTests {
    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        RulesClassifier rc = new RulesClassifier();
        check("confirm en", rc.classify("Yes, I'll be there", Lang.EN) == Intent.CONFIRM);
        check("reschedule en", rc.classify("I can't make it", Lang.EN) == Intent.RESCHEDULE);
        check("cancel beats reschedule", rc.classify("cancel it, I can't make it", Lang.EN) == Intent.CANCEL);
        check("human beats everything", rc.classify("yes but let me talk to a nurse", Lang.EN) == Intent.HUMAN);
        check("spanish accents stripped", rc.classify("Sí, ahí estaré", Lang.ES) == Intent.CONFIRM);
        check("blank is unclear", rc.classify("   ", Lang.EN) == Intent.UNCLEAR);

        check("redact phone", Redactor.redact("call 631-555-0142").equals("call [PHONE]"));
        check("redact name", Redactor.redact("my name is John Smith").equals("my name is [NAME]"));
        check("redact mrn", Redactor.redact("MRN is 448812").equals("MRN [ID]"));
        check("redact dob", Redactor.redact("born 04/12/1990").equals("born [DATE]"));
        check("redact email", Redactor.redact("a.b@mail.com").equals("[EMAIL]"));

        check("language switch", LanguageDetector.detect("Español", Lang.EN) == Lang.ES);
        check("language stays", LanguageDetector.detect("Tuesday", Lang.EN) == Lang.EN);
        check("spanish without keyword", LanguageDetector.detect("Tengo trabajo mañana", Lang.EN) == Lang.ES);
        check("short spanish slot keeps es", LanguageDetector.detect("el jueves", Lang.ES) == Lang.ES);
        check("english sentence stays en", LanguageDetector.detect("I need to reschedule please", Lang.EN) == Lang.EN);

        CallSession s = new CallSession(rc, "tomorrow");
        s.greet();
        s.hear("I need to reschedule");
        Reply r = s.hear("Thursday");
        check("reschedule flow", r.done() && s.outcome() == Outcome.RESCHEDULED && "Thursday at 2 p.m.".equals(s.chosenSlot()));

        CallSession u = new CallSession(rc, "tomorrow");
        u.greet();
        check("first unclear reprompts", !u.hear("hmm").done());
        check("second unclear hands off", u.hear("what").handoff() && u.outcome() == Outcome.HANDOFF);

        CallSession p = new CallSession(rc, "tomorrow");
        p.greet();
        p.hear("cancel, my number is 631 555 0142");
        check("transcript redacted", p.transcript().stream().noneMatch(t -> t.contains("0142")));

        String g = Twiml.respond(new Reply("Hi & bye", Lang.ES, false, false), "https://x/gather", "+1");
        check("twiml gather spanish", g.contains("<Gather input=\"speech\"") && g.contains("es-US") && g.contains("Hi &amp; bye"));
        check("twiml dial on handoff", Twiml.respond(new Reply("x", Lang.EN, true, true), "u", "+15555550100").contains("<Dial>+15555550100</Dial>"));
        check("twiml hangup when done", Twiml.respond(new Reply("x", Lang.EN, true, false), "u", "+1").contains("<Hangup/>"));

        check("llm parse ok", LlmClassifier.parse("{\"text\": \"RESCHEDULE\\n\"}").orElse(null) == Intent.RESCHEDULE);
        check("llm parse junk", LlmClassifier.parse("{\"text\": \"maybe\"}").isEmpty());
        check("llm falls back offline", new LlmClassifier("bad-key", "x").classify("yes", Lang.EN) == Intent.CONFIRM);

        // Expected value computed with the official twilio Python SDK RequestValidator
        Map<String, String> params = new HashMap<>();
        params.put("CallSid", "CA1234567890ABCDE");
        params.put("Caller", "+12349013030");
        params.put("Digits", "1234");
        params.put("From", "+12349013030");
        params.put("To", "+18005551212");
        String sig = TwilioSignature.compute("12345", "https://mycompany.com/myapp.php?foo=1&bar=2", params);
        check("twilio signature matches docs", sig.equals("0/KCTR6DLpKmkAf8muzZqo1nDgQ="));
        check("twilio signature rejects tamper", !TwilioSignature.valid("12345", "https://evil.com", params, sig));

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else { failed++; System.out.println("FAIL " + name); }
    }
}
