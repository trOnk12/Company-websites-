1. Quote: "\"Great\" 60%, \"Good\" 30%, \"Fine\" 20%"
Problem: The probabilities add up to 110%, but the same sentence says probability is "a share of 100%".
Fix: Use numbers that sum to 100, for example "Great" 60%, "Good" 30%, "Fine" 10%.

2. Quote: "Ask for a strict take (high temperature) and you get nearly the same performance every night. Ask for a free one (low temperature) and every night is different."
Problem: The analogy reverses temperature. Low temperature gives consistent output and high temperature gives varied output. This also contradicts the lesson's own definitions of Higher and Lower.
Fix: "Ask for a strict take (low temperature) and you get nearly the same performance every night. Ask for a free one (high temperature) and every night is different."

3. Quote: "Every current model accepts a temperature parameter."
Problem: This contradicts the preceding clause, "when the chosen model supports it". It is also false. Some current models, such as certain reasoning or extended-thinking configurations and newer model versions, restrict or reject temperature or other sampling parameters. I'm fairly sure of this, but check the current docs for the exact models.
Fix: Delete the sentence, or replace it with "Not every model or configuration lets you set temperature, so check the docs for the one you use."

4. Quote: "But Anthropic's documentation is explicit: even at temperature 0, results aren't fully deterministic ... and identical inputs might produce different outputs."
Problem: This is attributed to the Glossary, but the quoted text in Sources is only partly verified. I'm unsure whether the glossary has this exact wording. The "Higher temperatures lead to more creative and diverse outputs…" part reads like the glossary. The "Even with temperature set to 0, the results will not be fully deterministic" line may come from the API reference or the "Messages" docs instead. The "..." elisions in the quote also join separate passages. If the line is not in the glossary, the citation is misattributed.
Fix: Confirm the quote against the live page and cite the page where it actually appears. If it can't be matched word for word, paraphrase instead of using quotation marks.

5. Quote: "Usually the likely one; sometimes not. Once a different token is picked, the model steers back to the likely path within a few tokens."
Problem: This is stated as a fact, but it isn't a guaranteed property of language models. One unlikely token can send the whole rest of the output down a different path, which is why outputs diverge. It also undercuts the lesson's own point that outputs differ between runs.
Fix: Delete the sentence, or say "Once a different token is picked, everything after it is generated from that new choice, so the output can drift down a different path."

6. Quote: "Higher: less likely tokens get picked more often. More varied, more creative, sometimes less accurate."
Problem: This is mostly fine. "More predictable, more repetitive" under Lower is also fine. I'm noting this only to say that the quiz feedback "higher temperature makes the model read the receipt less carefully" (item 7) is the real problem.
Fix: None for this line.

7. Quote: "It does: higher temperature makes the model read the receipt less carefully."
Problem: This is wrong as a mechanism. Temperature only changes how the next token is sampled. It doesn't change how carefully the model reads the input. A high temperature can pick less likely tokens, so the extracted value can be wrong, but "reads less carefully" is inaccurate. The option "It doesn't matter, because extraction has only one right answer" is also partly right, since one right answer is the reason to want low temperature, and the feedback should say so.
Fix: "It does: higher temperature makes less likely tokens get picked more often, which can turn a correct date or amount into a wrong one. Extraction wants the most likely answer."

8. Quote: "Yes, because temperature 0 always picks the single most likely token >> Anthropic's docs say even at 0 the results won't be fully deterministic."
Problem: The feedback is acceptable. It does not explain why: even greedy decoding can differ between runs because of floating-point and batching or hardware differences, and the model or serving setup can change. The lesson says "across model revisions or serving configurations" elsewhere, so this is only a note.
Fix: Optional, add "(even picking the top token can vary with how the request is served)".

9. Quote: "Sampling is choosing the next token at random by likelihood, while temperature sets how adventurous that choice is"
Problem: No factual error. It matches the building-block text.
Fix: None.

10. Quote: "Only if the prompt is shorter than one sentence >> Prompt length doesn't make the output deterministic."
Problem: No factual error.
Fix: None.

11. Quote: "Puzzle 1 said the model picks the next token."
Problem: The lesson says puzzle 1 introduced this. By the course description, puzzle 1 is tokens (the model writes one token at a time), which matches, so this is fine. The wording "Puzzle 1 said the model picks the next token" is not an error.
Fix: None.

Summary of confirmed errors: items 1, 2 and 7 are definite. Item 3 is very likely. Items 4 and 5 are likely or worth verifying. Items 6 and 8 to 11 are notes only and need no change.
