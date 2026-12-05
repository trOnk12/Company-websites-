1. Quote: `"Great" 60%, "Good" 30%, "Fine" 20%`
Problem: The lesson defines probability as "a share of 100%", but these add up to 110%.
Fix: Change to 60%, 30%, 10% (or 60/25/15).

2. Quote: `Once a different token is picked, the model steers back to the likely path within a few tokens.`
Problem: This is unsupported and generally false. Every later token is conditioned on the one that was picked, so one different token can send the whole answer in a different direction. That is why outputs diverge. The claim also undercuts the lesson's point about varying outputs.
Fix: Delete it, or say "Once a different token is picked, every later token is generated from that new start, so the answer can drift further and further from the other versions."

3. Quote: `Every current model accepts a temperature parameter.`
Problem: This is false, and it contradicts the sentence before it ("when the chosen model supports it"). Some current models, such as reasoning models and some Claude models in certain modes like extended thinking, restrict or reject changes to temperature or other sampling settings.
Fix: "Not every model lets you set temperature, so check the docs for the model you use."

4. Quote: `Ask for a strict take (high temperature) and you get nearly the same performance every night. Ask for a free one (low temperature) and every night is different.`
Problem: The temperature labels are swapped. Low temperature gives the consistent take, and high temperature gives the varied one. The analogy also contradicts the lesson's own definitions.
Fix: "strict take (low temperature)" and "free one (high temperature)".

5. Quote (Sources): `"Even with temperature set to 0, the results will not be fully deterministic, and identical inputs might produce different outputs across API calls."` attributed to the Anthropic Glossary, Temperature. The same attribution appears in the body: "Anthropic's documentation is explicit".
Problem: I am not certain, but this looks misattributed. As far as I know, the glossary entry only has the first quote about creative versus conservative outputs. The caveat about temperature 0 comes from the Messages API reference description of the `temperature` parameter, and the wording is shorter ("even with a temperature of 0.0, the results will not be fully deterministic"). The second quote may also be a paraphrase rather than verbatim.
Fix: Cite the Messages API reference for the temperature parameter for the temperature-0 quote, copy the wording exactly, and keep the glossary only for the first quote. If this can't be checked, paraphrase instead of using quotation marks.

6. Quote (quiz 2, wrong-option feedback): `It does: higher temperature makes the model read the receipt less carefully.`
Problem: This is inaccurate. Temperature only changes how the next token is sampled. It does not affect how carefully the model reads the input.
Fix: "It does: a higher temperature makes the model more likely to pick a less likely token, so the extracted date or amount could change from run to run."

Checked and found no problem: quiz 1 (the option marked correct is right), quiz 3, the "model picks next token one at a time" framing, and the claim that low temperature reduces variation but doesn't guarantee identical outputs.
