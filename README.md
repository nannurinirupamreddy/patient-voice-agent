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

| Set | Rules | Gemini 2.5 Flash |
|---|---|---|
| `eval/calls.tsv`: 20 calls, used while writing the rules | 20/20 | – |
| `eval/holdout.tsv`: 10 calls, written after the rules were frozen | 6/10 | 6/10 (first run, see below) |
| `eval/holdout2.tsv`: 10 calls, written before any Gemini run on them | **4/10** | **10/10** (13/13 turns answered by Gemini, 0 fallbacks) |

No transcript in any set kept PHI after redaction.

**What changed between the two Gemini runs.** The first run used a 4-second timeout while 2.5 Flash was thinking, so some turns silently fell back to rules; the prompt also had no context about the question asked. The fix: 15-second timeout, thinking off, temperature 0, one retry on 429/5xx, the agent's question in the prompt, and a count of Gemini answers vs fallbacks. Because that prompt change came after seeing `holdout.tsv`, a fresh `holdout2.tsv` was written before measuring again.

**Language.** On `holdout2` the Gemini run picked the right outcome on every call but answered 2 Spanish callers in English ("Tengo trabajo mañana" had no Spanish keyword). The language detector now counts Spanish and English function words instead of matching phrases; it gets 40/40 across all three sets. That fix was made after seeing those 2 misses.

Ten calls is a small sample; treat these as a smoke test, not a benchmark.

## Run

```bash
javac -d out $(find src -name '*.java')
java -cp out voice.AllTests                         # 28 tests
java -cp out voice.eval.RunEval eval/holdout.tsv    # rules
GEMINI_API_KEY=... java -cp out voice.eval.RunEval eval/holdout.tsv eval/holdout_gemini.md
java -cp out voice.VoiceServer                      # PORT, PUBLIC_URL, TWILIO_AUTH_TOKEN, STAFF_NUMBER
```

Point a Twilio number's Voice webhook at `PUBLIC_URL/voice` (e.g. through ngrok). Keep keys in environment variables or Codespaces secrets, never in the repo.
