package voice;

/** Builds the TwiML XML that tells Twilio what to say, when to listen, and when to transfer. */
public final class Twiml {
    private Twiml() {}

    public static String respond(Reply r, String gatherUrl, String staffNumber) {
        String voice = r.lang() == Lang.ES ? "Polly.Lupe" : "Polly.Joanna";
        String say = "<Say voice=\"" + voice + "\" language=\"" + r.lang().twilioCode + "\">" + escape(r.text()) + "</Say>";
        if (r.handoff()) return wrap(say + "<Dial>" + escape(staffNumber) + "</Dial>");
        if (r.done()) return wrap(say + "<Hangup/>");
        return wrap("<Gather input=\"speech\" speechTimeout=\"auto\" language=\"" + r.lang().twilioCode
            + "\" action=\"" + escape(gatherUrl) + "\" method=\"POST\">" + say + "</Gather>"
            + "<Redirect method=\"POST\">" + escape(gatherUrl) + "</Redirect>");
    }

    private static String wrap(String body) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Response>" + body + "</Response>";
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
