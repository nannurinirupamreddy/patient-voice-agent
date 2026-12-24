# Patient Reminder Voice Agent

A phone agent that calls a patient about an upcoming appointment and lets them **confirm, reschedule, or cancel** by voice, in **English or Spanish**, and transfers to clinic staff when it is unsure. Plain Java 21, no dependencies.

## How a call works

```
Twilio call ──POST /voice──▶ greet + <Gather input="speech">
patient speaks ─ Twilio speech-to-text ─POST /gather (SpeechResult)──▶ CallSession
   CallSession: detect language → classify intent → next step → TwiML <Say> (Polly text-to-speech)
   CONFIRM → confirm + hang up      RESCHEDULE → offer 2 slots → pick one
   CANCEL  → cancel + hang up       HUMAN, or unclear twice in a row → <Dial> staff
```

- **Intent classifier**: `RulesClassifier` (English/Spanish keywords, accents normalized) or `LlmClassifier` (Gemini; falls back to rules on error, timeout, or an unparseable answer).
- **PHI redaction**: `Redactor` strips names, dates, phone numbers, emails, and MRN/member IDs before a transcript is stored *or* sent to the LLM.
- **Security**: every webhook checks `X-Twilio-Signature` (HMAC-SHA1); tested against the value from Twilio's own SDK.
- **Concurrency**: sessions keyed by `CallSid` in a `ConcurrentHashMap`, requests on an 8-thread pool.

## Results

| Set | Classifier | Outcome correct | Language | PHI left in logs |
|---|---|---|---|---|
| `eval/calls.tsv` (20 calls, used while writing rules) | Rules | 20/20 | 20/20 | 0/20 |
| `eval/holdout.tsv` (10 calls, written after rules were frozen) | Rules | **6/10** | 10/10 | 0/10 |
| `eval/holdout.tsv` | Gemini | *run below* | | |

The rules miss replies with no keyword ("Of course, see you then", "Not tomorrow, I'm traveling"). That gap is the reason for the LLM classifier.

## Run

```bash
javac -d out $(find src -name '*.java')
java -cp out voice.AllTests                         # 25 tests
java -cp out voice.eval.RunEval eval/holdout.tsv    # rules
GEMINI_API_KEY=... java -cp out voice.eval.RunEval eval/holdout.tsv eval/holdout_gemini.md
java -cp out voice.VoiceServer                      # PORT, PUBLIC_URL, TWILIO_AUTH_TOKEN, STAFF_NUMBER
```

Point a Twilio number's Voice webhook at `PUBLIC_URL/voice` (e.g. through ngrok). Keep keys in environment variables or Codespaces secrets, never in the repo.
