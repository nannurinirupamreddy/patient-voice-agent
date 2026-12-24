# Scripted call evaluation

Classifier: RulesClassifier

| Call | Expected | Got | Language | Turns | PHI in log |
|---|---|---|---|---|---|
| 1 | CONFIRMED | CONFIRMED ✓ | EN | 1 | none |
| 2 | CONFIRMED | CONFIRMED ✓ | EN | 1 | none |
| 3 | CONFIRMED | CONFIRMED ✓ | EN | 2 | none |
| 4 | RESCHEDULED | RESCHEDULED ✓ | EN | 2 | none |
| 5 | RESCHEDULED | RESCHEDULED ✓ | EN | 2 | none |
| 6 | RESCHEDULED | RESCHEDULED ✓ | EN | 3 | none |
| 7 | CANCELLED | CANCELLED ✓ | EN | 1 | none |
| 8 | CANCELLED | CANCELLED ✓ | EN | 1 | none |
| 9 | HANDOFF | HANDOFF ✓ | EN | 1 | none |
| 10 | HANDOFF | HANDOFF ✓ | EN | 1 | none |
| 11 | HANDOFF | HANDOFF ✓ | EN | 2 | none |
| 12 | HANDOFF | HANDOFF ✓ | EN | 2 | none |
| 13 | CONFIRMED | CONFIRMED ✓ | ES | 2 | none |
| 14 | CONFIRMED | CONFIRMED ✓ | ES | 1 | none |
| 15 | RESCHEDULED | RESCHEDULED ✓ | ES | 2 | none |
| 16 | RESCHEDULED | RESCHEDULED ✓ | ES | 2 | none |
| 17 | CANCELLED | CANCELLED ✓ | ES | 1 | none |
| 18 | HANDOFF | HANDOFF ✓ | ES | 1 | none |
| 19 | HANDOFF | HANDOFF ✓ | ES | 3 | none |
| 20 | CONFIRMED | CONFIRMED ✓ | EN | 1 | none |

**Outcome correct: 20/20**  
Language correct: 20/20  
Spanish calls correct: 7/7  
Handoffs caught: 6/6  
Unneeded handoffs: 0  
Transcripts with PHI left after redaction: 0/20
