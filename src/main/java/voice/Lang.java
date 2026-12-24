package voice;

/** Supported call languages and the Twilio speech-recognition code for each. */
public enum Lang {
    EN("en-US"), ES("es-US");

    public final String twilioCode;

    Lang(String twilioCode) { this.twilioCode = twilioCode; }
}
