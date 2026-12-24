package voice;

import java.util.ArrayList;
import java.util.List;

/**
 * One reminder call. Flow: greet -> ask to confirm -> confirm, cancel, or offer 2 new slots.
 * Hands off to staff when the patient asks for a person or is unclear twice in a row.
 * Only redacted text is ever stored in the transcript.
 */
public final class CallSession {
    enum Step { ASK_CONFIRM, PICK_SLOT, DONE }

    static final int MAX_UNCLEAR = 2;
    static final List<String> SLOTS_EN = List.of("Tuesday at 10 a.m.", "Thursday at 2 p.m.");
    static final List<String> SLOTS_ES = List.of("el martes a las 10 de la mañana", "el jueves a las 2 de la tarde");

    private final IntentClassifier classifier;
    private final String appointment;
    private Lang lang = Lang.EN;
    private Step step = Step.ASK_CONFIRM;
    private Outcome outcome = Outcome.IN_PROGRESS;
    private int unclearInARow = 0;
    private String chosenSlot = null;
    private final List<String> transcript = new ArrayList<>();
    private String lastAgentLine = "";

    public CallSession(IntentClassifier classifier, String appointment) {
        this.classifier = classifier;
        this.appointment = appointment;
    }

    public Reply greet() {
        String text = "Hi, this is the clinic calling about your appointment " + appointment
            + ". Can you confirm you will make it? Para español, diga español.";
        transcript.add("agent: " + text);
        lastAgentLine = text;
        return new Reply(text, lang, false, false);
    }

    public Reply hear(String utterance) {
        transcript.add("patient: " + Redactor.redact(utterance));
        lang = LanguageDetector.detect(utterance, lang);
        Reply r = step == Step.PICK_SLOT ? pickSlot(utterance) : askConfirm(utterance);
        transcript.add("agent: " + r.text());
        lastAgentLine = r.text();
        return r;
    }

    private Reply askConfirm(String utterance) {
        String u = RulesClassifier.normalize(utterance);
        if (u.trim().equals("espanol") || u.trim().equals("spanish")) {
            return say("Claro. Le llamamos de la clínica por su cita. ¿Puede confirmar que asistirá?",
                       "Sure. Can you confirm you will make your appointment?");
        }
        Intent intent = classifier.classify(utterance, lang, lastAgentLine);
        switch (intent) {
            case HUMAN: return handoff();
            case CONFIRM: return finish(Outcome.CONFIRMED,
                "Perfecto, su cita está confirmada. ¡Gracias!", "Great, your appointment is confirmed. Thank you!");
            case CANCEL: return finish(Outcome.CANCELLED,
                "Entendido, cancelamos su cita. Gracias por avisarnos.", "Okay, I have cancelled your appointment. Thanks for letting us know.");
            case RESCHEDULE:
                step = Step.PICK_SLOT;
                unclearInARow = 0;
                return say("Podemos ofrecerle " + SLOTS_ES.get(0) + " o " + SLOTS_ES.get(1) + ". ¿Cuál prefiere?",
                           "We can offer " + SLOTS_EN.get(0) + " or " + SLOTS_EN.get(1) + ". Which works better?");
            default: return unclear();
        }
    }

    private Reply pickSlot(String utterance) {
        String u = RulesClassifier.normalize(utterance);
        Intent intent = classifier.classify(utterance, lang, lastAgentLine);
        if (intent == Intent.HUMAN) return handoff();
        int slot = u.contains(" tuesday ") || u.contains(" martes ") || u.contains(" first ") || u.contains(" primero ") ? 0
                 : u.contains(" thursday ") || u.contains(" jueves ") || u.contains(" second ") || u.contains(" segundo ") ? 1 : -1;
        if (slot < 0) return unclear();
        chosenSlot = SLOTS_EN.get(slot);
        return finish(Outcome.RESCHEDULED, "Listo, su nueva cita es " + SLOTS_ES.get(slot) + ". ¡Gracias!",
                      "Done, your new appointment is " + SLOTS_EN.get(slot) + ". Thank you!");
    }

    private Reply unclear() {
        unclearInARow++;
        if (unclearInARow >= MAX_UNCLEAR) return handoff();
        return say("Perdón, no le entendí. ¿Puede repetirlo?", "Sorry, I didn't catch that. Could you say it again?");
    }

    private Reply handoff() {
        outcome = Outcome.HANDOFF;
        step = Step.DONE;
        return new Reply(lang == Lang.ES ? "Le comunico con alguien de nuestro equipo." : "Let me connect you with someone from our team.",
                         lang, true, true);
    }

    private Reply finish(Outcome o, String es, String en) {
        outcome = o;
        step = Step.DONE;
        return new Reply(lang == Lang.ES ? es : en, lang, true, false);
    }

    private Reply say(String es, String en) {
        return new Reply(lang == Lang.ES ? es : en, lang, false, false);
    }

    public Outcome outcome() { return outcome; }
    public Lang lang() { return lang; }
    public String chosenSlot() { return chosenSlot; }
    public List<String> transcript() { return List.copyOf(transcript); }
}
