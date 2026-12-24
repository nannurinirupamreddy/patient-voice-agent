package voice.eval;

import voice.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Plays each scripted call through a CallSession and scores outcome, language, and redaction. */
public final class RunEval {
    record Row(String id, Outcome expected, Outcome got, Lang expLang, Lang gotLang, int turns, boolean leak) {}

    private static final Pattern LEAK = Pattern.compile("\\d{3}[\\s.-]?\\d{3}[\\s.-]?\\d{4}|MRN\\s*(is)?\\s*\\d|Smith");

    public static void main(String[] args) throws Exception {
        Path file = Path.of(args.length > 0 ? args[0] : "eval/calls.tsv");
        String out = args.length > 1 ? args[1] : null;
        IntentClassifier c = new RulesClassifier();
        String key = System.getenv("GEMINI_API_KEY");
        if (key != null && !key.isBlank()) c = new LlmClassifier(key, System.getenv().getOrDefault("GEMINI_MODEL", "gemini-2.5-flash"));

        List<Row> rows = new ArrayList<>();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            CallSession s = new CallSession(c, "tomorrow at 9 a.m.");
            s.greet();
            int turns = 0;
            for (String turn : f[3].split("\\|")) {
                turns++;
                if (s.hear(turn).done()) break;
            }
            boolean leak = s.transcript().stream().anyMatch(t -> LEAK.matcher(t).find());
            rows.add(new Row(f[0], Outcome.valueOf(f[1]), s.outcome(), Lang.valueOf(f[2]), s.lang(), turns, leak));
        }

        long correct = rows.stream().filter(r -> r.expected() == r.got()).count();
        long langOk = rows.stream().filter(r -> r.expLang() == r.gotLang()).count();
        long leaks = rows.stream().filter(Row::leak).count();
        long handoffs = rows.stream().filter(r -> r.expected() == Outcome.HANDOFF).count();
        long handoffOk = rows.stream().filter(r -> r.expected() == Outcome.HANDOFF && r.got() == Outcome.HANDOFF).count();
        long wrongHandoff = rows.stream().filter(r -> r.expected() != Outcome.HANDOFF && r.got() == Outcome.HANDOFF).count();
        long es = rows.stream().filter(r -> r.expLang() == Lang.ES).count();
        long esOk = rows.stream().filter(r -> r.expLang() == Lang.ES && r.expected() == r.got()).count();

        StringBuilder md = new StringBuilder("# Scripted call evaluation\n\nClassifier: " + c.getClass().getSimpleName() + "\n\n");
        md.append("| Call | Expected | Got | Language | Turns | PHI in log |\n|---|---|---|---|---|---|\n");
        for (Row r : rows) md.append("| ").append(r.id()).append(" | ").append(r.expected()).append(" | ").append(r.got())
            .append(r.expected() == r.got() ? " ✓" : " ✗").append(" | ").append(r.gotLang()).append(" | ")
            .append(r.turns()).append(" | ").append(r.leak() ? "LEAK" : "none").append(" |\n");
        md.append("\n**Outcome correct: ").append(correct).append("/").append(rows.size()).append("**  \n")
          .append("Language correct: ").append(langOk).append("/").append(rows.size()).append("  \n")
          .append("Spanish calls correct: ").append(esOk).append("/").append(es).append("  \n")
          .append("Handoffs caught: ").append(handoffOk).append("/").append(handoffs).append("  \n")
          .append("Unneeded handoffs: ").append(wrongHandoff).append("  \n")
          .append(c instanceof LlmClassifier l ? "Turns answered by Gemini: " + l.llmAnswers() + "/" + (l.llmAnswers() + l.fallbacks()) + " (rest fell back to rules)  \n" : "")
          .append("Transcripts with PHI left after redaction: ").append(leaks).append("/").append(rows.size()).append("\n");
        System.out.print(md);
        if (out != null) Files.writeString(Path.of(out), md.toString());
        if (leaks > 0) System.exit(1);
    }
}
