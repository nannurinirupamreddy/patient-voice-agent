# Scripted call evaluation

Classifier: RulesClassifier

| Call | Expected | Got | Language | Turns | PHI in log |
|---|---|---|---|---|---|
| 21 | RESCHEDULED | HANDOFF ✗ | EN | 2 | none |
| 22 | CONFIRMED | IN_PROGRESS ✗ | EN | 1 | none |
| 23 | CANCELLED | IN_PROGRESS ✗ | EN | 1 | none |
| 24 | RESCHEDULED | HANDOFF ✗ | EN | 2 | none |
| 25 | HANDOFF | HANDOFF ✓ | EN | 2 | none |
| 26 | CONFIRMED | CONFIRMED ✓ | EN | 1 | none |
| 27 | RESCHEDULED | RESCHEDULED ✓ | ES | 2 | none |
| 28 | CONFIRMED | CONFIRMED ✓ | ES | 1 | none |
| 29 | CANCELLED | CANCELLED ✓ | ES | 1 | none |
| 30 | HANDOFF | HANDOFF ✓ | EN | 2 | none |

**Outcome correct: 6/10**  
Language correct: 10/10  
Spanish calls correct: 3/3  
Handoffs caught: 2/2  
Unneeded handoffs: 2  
Transcripts with PHI left after redaction: 0/10
