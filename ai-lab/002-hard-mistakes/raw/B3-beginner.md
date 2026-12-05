1. Quote: `"Great" 60%, "Good" 30%, "Fine" 20%`
Problem: These add up to 110%, but the text just said the probabilities are "a share of 100%". A beginner will stop and wonder if they misunderstood.
Fix: Use numbers that sum to 100, for example 60%, 30%, 10%. Say they are made-up example numbers.

2. Quote: `Ask for a strict take (high temperature) and you get nearly the same performance every night. Ask for a free one (low temperature) and every night is different.`
Problem: The analogy is backwards. The lesson says high temperature gives more varied output and low temperature gives more predictable output. As written, "strict" is paired with high and "free" with low. Quiz question 2 and the temperature bullets then point the opposite way.
Fix: Swap them. "Strict take (low temperature) gives nearly the same performance every night. Free take (high temperature) means every night is different." Also say what the musician stands for: the model, the standard is the prompt, and the choice of notes is the sampling.

3. Quote: `use a low temperature when the chosen model supports it` and, a few lines later, `Every current model accepts a temperature parameter.`
Problem: These contradict each other. If every model accepts it, "when the model supports it" makes no sense. I also can't tell whether I should trust the second claim. I'm not sure it's true for all models.
Fix: Keep one. For example, "use a low temperature (check that your model lets you set it)". Delete the "every current model" sentence unless it is verified.

4. Quote: `Once a different token is picked, the model steers back to the likely path within a few tokens.`
Problem: This is a new claim with no explanation, and it clashes with the problem section. If the model always steered back, the summaries would barely differ, yet the lesson says the answers differ. I also remember from puzzle 1 that each token is predicted from all the tokens before it, so I can't see why one odd pick would be undone.
Fix: Remove it. Or explain it, and say that small differences can still add up to a different summary.

5. Quote: `Then one is chosen by **sampling**. Usually the likely one; sometimes not.`
Problem: A step is missing. It never says how a pick is made from the percentages, such as a weighted dice roll. It also never says what temperature does to the percentages. "More adventurous" is the only explanation, and that is vague. Quiz question 3 then calls sampling "at random by likelihood", which the text never said.
Fix: Add one line: "Think of a weighted dice roll: 60% Great means it lands on Great about 6 times in 10." Then say that temperature makes the weights flatter (high) or more lopsided (low).

6. Quote: `even at temperature 0, results aren't fully deterministic`
Problem: The lesson never says what temperature 0 does. The quiz distractor says "temperature 0 always picks the single most likely token", and I find that convincing. The lesson gives no reason why that is wrong. The summary also promises "why it never reaches zero", but no reason is given. The only evidence is "the docs say so". I can't connect the quiz feedback to anything I was taught.
Fix: Say that temperature 0 means "always pick the top token". Then give at least one plain reason it still varies, for example the computation runs on different hardware or batches and tiny number differences can flip a close call. If you don't want to explain that, change the summary so it doesn't promise a reason.

7. Quote: `(the same input always giving the same output)`
Problem: "deterministic" appears in the takeaway and summary before it is defined, and the definition is tucked into a parenthesis later. The takeaway also says "temperature 0 isn't fully deterministic" without explaining the term.
Fix: Define it where it first appears, in the problem section or the building block. For example: "deterministic means the same input always gives the same output."

8. Quote: `across model revisions or serving configurations`
Problem: "model revisions" and "serving configurations" were never taught in puzzles 0-3. I don't know what they are.
Fix: Replace with plain words, such as "after the provider updates the model or changes its servers", or drop it.

9. Quote: `Your app extracts a date and an amount from a receipt photo.`
Problem: Sending photos to the model was never taught in puzzles 0-3. This adds a new idea to a quiz about temperature. "Extracts a date and an amount" is also a different task from the text's examples ("extracting fields or summarising").
Fix: Use "a receipt's text", or "a pasted receipt".

10. Quote: `It does: higher temperature makes the model read the receipt less carefully.`
Problem: The lesson never says that. It only says higher temperature gives "more varied, sometimes less accurate" output. "Reads less carefully" suggests the model is reading and paying attention, which isn't how the lesson described it.
Fix: "It does: higher temperature means a less likely, and possibly wrong, token can be picked."

11. Quote: `A high one, since receipts vary a lot from shop to shop >> Varied inputs don't need varied outputs; you want consistency.`
Problem: This is fine as feedback, but it mixes up "inputs" and "outputs". I only guessed what was meant after rereading.
Fix: Say "Receipts differing doesn't mean the answer format should differ."

12. Quote: `Sampling is choosing the next token at random by likelihood, while temperature sets how adventurous that choice is` versus `Sampling sets how adventurous the choice is, while temperature is choosing the token at random`
Problem: This question tests wording, not understanding. The two options are the same two sentences with the terms swapped, so I can pass it by remembering which word came first.
Fix: Ask something I have to apply, for example "You want a stable summary. What do you change?" with options such as temperature or sampling.

13. Quote: `For brainstorming, compare settings on representative examples.`
Problem: This is a confusing jump. The sentence before is about low temperature. For brainstorming the lesson never says "use high", and "representative examples" is not explained. The same applies to `keep a set of example inputs and check the answers in bulk`: how do I check them without exact strings?
Fix: "For brainstorming, a higher temperature gives more varied ideas." For quality, say how to check, for example "run 20 reviews and count how many summaries mention the main complaint."

14. Quote: `Is the model broken?`
Problem: The question is asked in the problem section, but the lesson never answers it with a clear "no". I have to infer it.
Fix: Add a short answer after the building block: "No. This is by design. The model chooses by chance."

15. Quote: `Your test calls the model with the same review`
Problem: "review" is ambiguous. It could be a code review, or a customer review whose summary is tested. The summary says "the model's summary".
Fix: "the same customer review" or "the same text".

16. Quote: `Test what must be true: valid JSON, the required fields present`
Problem: JSON and "required fields" appear with no earlier setup. The test in the problem section asked for a summary, not JSON. A summary doesn't naturally have fields.
Fix: Give a summary-based example first, such as "the summary is under 50 words and mentions the product name". Then add JSON as a second example.

17. Quote: `Anthropic's documentation is explicit` and the link to the glossary
Problem: The "Check yourself" feedback and sources lean on "the docs say so". That is an appeal to authority, not an explanation. This ties into problem 6.
Fix: Keep the source, but give the reason in the lesson text so the quiz answers follow from what was taught.
