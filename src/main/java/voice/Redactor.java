package voice;

import java.util.List;
import java.util.regex.Pattern;

/** Removes protected health information from transcripts before anything is logged. */
public final class Redactor {
    private record Rule(Pattern pattern, String replacement) {}

    private static final List<Rule> RULES = List.of(
        new Rule(Pattern.compile("(?i)\\b(my name is|i am|i'm|me llamo|soy)\\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+(\\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+)?"), "$1 [NAME]"),
        new Rule(Pattern.compile("\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}\\b"), "[DATE]"),
        new Rule(Pattern.compile("(?i)\\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\.?\\s+\\d{1,2}(st|nd|rd|th)?,?\\s+(19|20)\\d{2}\\b"), "[DATE]"),
        new Rule(Pattern.compile("\\(?\\b\\d{3}\\)?[\\s.-]?\\d{3}[\\s.-]?\\d{4}\\b"), "[PHONE]"),
        new Rule(Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+"), "[EMAIL]"),
        new Rule(Pattern.compile("(?i)\\b(mrn|medical record( number)?|member id)\\s*(is|:|#)?\\s*\\w+"), "$1 [ID]")
    );

    private Redactor() {}

    public static String redact(String text) {
        String out = text == null ? "" : text;
        for (Rule r : RULES) out = r.pattern().matcher(out).replaceAll(r.replacement());
        return out;
    }

    public static int ruleCount() { return RULES.size(); }
}
