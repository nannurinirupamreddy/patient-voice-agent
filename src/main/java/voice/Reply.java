package voice;

/** What the agent says next, in which language, and whether the call is done or goes to staff. */
public record Reply(String text, Lang lang, boolean done, boolean handoff) {}
