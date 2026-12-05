1. Quote: "Great" 60%, "Good" 30%, "Fine" 20%
   Problem: These probabilities add up to 110%, but the lesson has just defined probabilities as "a share of 100%". The example contradicts the definition.
   Fix: Use numbers that sum to 100, for example "Great" 60%, "Good" 30%, "Fine" 10%.

2. Quote: "Ask for a strict take (high temperature) and you get nearly the same performance every night. Ask for a free one (low temperature) and every night is different."
   Problem: The analogy has temperature backwards. The lesson itself says low temperature gives predictable output and high temperature gives varied output.
   Fix: "Ask for a strict take (low temperature) and you get nearly the same performance every night. Ask for a free one (high temperature) and every night is different. Even the strict take isn't a recording."

3. Quote: "Every current model accepts a temperature parameter."
   Problem: This is false, and it contradicts the sentence just before it ("when the chosen model supports it"). Some current models restrict or reject sampling parameters. For example, some newer Claude models reject non-default temperature settings, and reasoning or extended-thinking modes restrict temperature. I'm confident that some models restrict it, but not which ones, so check the current docs before naming any.
   Fix: Delete the sentence, or replace it with "Not every model or mode lets you set temperature, so check the docs for the model you use."

4. Quote: "But Anthropic's documentation is explicit: even at temperature 0, results aren't fully deterministic ... and identical inputs might produce different outputs."
   Problem: The sentence is accurate, but the lesson's own Sources section quotes the glossary as saying "across API calls", and the lesson drops that qualifier. I'm not sure the glossary page still has this wording. The bigger problem is that the lesson only attributes the claim to the Glossary, which is a glossary entry and not API reference or behaviour documentation.
   Fix: Verify the quote against the live page. If it can't be confirmed word for word, paraphrase it without quotation marks, or cite a page that does say it.

5. Quote: "Once a different token is picked, the model steers back to the likely path within a few tokens."
   Problem: This is stated as a fact about how models behave, but nothing supports it. A different early token often sends the whole continuation down a different path, which is why outputs diverge. This claim also weakens the lesson's own point that outputs differ between runs.
   Fix: Delete it, or say "A different token early on can change everything that follows, because each later token depends on the ones before it."

6. Quote: "You set temperature to 0. Can you now assert the exact output string in a test?::*No: even at 0 the output isn't guaranteed to be identical||Yes, because temperature 0 always picks the single most likely token >> Anthropic's docs say even at 0 the results won't be fully deterministic."
   Problem: The marked answer is correct. The feedback for the wrong option is slightly off, because it appeals to the docs without saying why "always picks the single most likely token" fails. In practice, ties and numerical differences in floating-point arithmetic on the serving hardware (batching and so on) can change which token comes out on top, even at 0.
   Fix: "Even at 0 the output can still vary, for example from tiny numerical differences on the serving hardware, so identical outputs aren't guaranteed."

7. Quote: "It doesn't matter, because extraction has only one right answer >> It does: higher temperature makes the model read the receipt less carefully."
   Problem: This is a loose description of what temperature does. Temperature changes how the next token is sampled. It doesn't change how carefully the model reads the image. Higher temperature raises the chance of picking a less likely token, which can produce a wrong value.
   Fix: "It does: higher temperature makes less likely tokens more likely to be picked, which can turn a correct date or amount into a wrong one."

8. Quote: "For an app feature that must be consistent, like extracting fields or summarising, use a low temperature ... For brainstorming, compare settings on representative examples."
   Problem: Not wrong, but the brainstorming sentence is an incomplete thought and doesn't say which direction to go. The first part also overlooks that a low temperature reduces variation without removing it, so it works as a mitigation only.
   Fix: "For brainstorming, try a higher temperature and compare settings on representative examples."

9. Quote: "Sampling is choosing the next token at random by likelihood"
   Problem: It's mostly fine, but it implies sampling is always random. At temperature 0 providers typically pick the most likely token (greedy decoding), which isn't random. The lesson states sampling in an unqualified way.
   Fix: "Sampling is choosing the next token using the probabilities, so likelier tokens are picked more often."

Note on item 3: this is the only item I'm confident is a factual error about APIs. Items 1 and 2 are definite internal contradictions. Items 4 to 9 are lower-severity or I'm unsure of them.
