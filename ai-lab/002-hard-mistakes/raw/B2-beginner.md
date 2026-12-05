1. Quote: `"Great" 60%, "Good" 30%, "Fine" 20%`
Problem: The three numbers add up to 110%, but the sentence just before calls a probability "a share of 100%". I would stop and doubt that I understood.
Fix: Use 60%, 30%, 10%. Say these numbers are made up as an example, and that each word is treated as one token (puzzle 1 said tokens can be pieces of words).

2. Quote: `Ask for a strict take (high temperature) and you get nearly the same performance every night. Ask for a free one (low temperature) and every night is different.`
Problem: This is backwards. The lesson says high temperature gives more varied text and low temperature gives more predictable text. The analogy contradicts the lesson, and the closing line about "the strict take" then misleads me about temperature 0.
Fix: Swap them. A strict take is low temperature and nearly identical every night. A free take is high temperature and different every night. Even the strict take isn't a recording.

3. Quote: `Once a different token is picked, the model steers back to the likely path within a few tokens.`
Problem: This is a new claim with no explanation or evidence. It also seems to clash with the lesson's point that outputs differ between runs: if the model steers back, why would whole summaries differ? As a beginner I can't tell what "steers back" means or why I need it.
Fix: Delete it. Or explain that each new token is chosen after the previous one, so one different pick changes everything after it, and say how that gives different summaries.

4. Quote: `Then one is chosen by **sampling**. Usually the likely one; sometimes not.`
Problem: "Sampling" is never really explained. The quiz then says sampling is "choosing the next token at random by likelihood", and "random" appears nowhere in the building-block text. The summary mentions randomness only in passing.
Fix: Define it with a picture, such as rolling a weighted die where 60% of the faces say "Great". Say the word "random" in the text, before the quiz uses it.

5. Quote: `Every current model accepts a temperature parameter.`
Problem: The sentence two lines earlier says "when the chosen model supports it", which implies some models don't. The two statements contradict each other.
Fix: Remove one. For example: "Most models accept a temperature setting. Check the docs for yours."

6. Quote: `For brainstorming, compare settings on representative examples.`
Problem: The previous sentence told me what to do for consistency (low temperature), so I expect the brainstorming advice to be "use high". Instead it says to compare settings, with no direction. I'm also left wondering what "compare settings" means.
Fix: Say "For brainstorming, a higher temperature gives more varied ideas. Try a few values on sample inputs."

7. Quote: `Even at temperature 0, results aren't fully deterministic (the same input always giving the same output), and identical inputs might produce different outputs.`
Problem: The lesson says lower temperature means the most likely token wins more often. A beginner would conclude that at 0 the top token always wins, so the output is fixed. The lesson gives no reason why it isn't, only "the docs say so". The quiz answer (question 1) then rests on authority alone.
"Deterministic" is defined in brackets only after it is used, and it also appears in the takeaway above the text. "Model revisions" and "serving configurations" are terms that were never taught.
Fix: Add one or two sentences on why. For example, the servers can do the arithmetic in a slightly different order, so near-ties between tokens can flip. Define "deterministic" before first use. Replace or explain "model revisions" and "serving configurations".

8. Quote: `even at temperature 0`
Problem: I was never told what the temperature number is, what range it has, that 0 is the lowest, or where to set it in the API call from puzzle 2. "Temperature 0" appears with no setup.
Fix: Add one sentence, for example "Temperature is a number you pass in the request. 0 is the lowest setting, and many APIs allow up to 1 or higher." Then show the field name in a small request example.

9. Quote: `You set temperature to 0. Can you now assert the exact output string in a test?` with the wrong option `Yes, because temperature 0 always picks the single most likely token`
Problem: This wrong option is exactly what the lesson's own logic suggests (see item 7), so it is a trap, not a mistake I could have avoided. The feedback only says "Anthropic's docs say…". The correct answer therefore doesn't follow from the text, only from a quoted authority.
Fix: Fix the text as in item 7 so that the feedback can point to a reason.

10. Quote: `Your app extracts a date and an amount from a receipt photo.`
Problem: Photos and images haven't been taught in puzzles 0-3. I don't know whether the model can read a photo, and I get distracted from the temperature question.
Fix: Use text input, for example "extracts a date and an amount from the text of a receipt".

11. Quote: `It does: higher temperature makes the model read the receipt less carefully.`
Problem: The lesson never says the model "reads carefully". It says higher temperature picks less likely tokens, and it says "sometimes less accurate". "Reads less carefully" is a new and misleading idea.
Fix: "It does: a higher temperature sometimes picks a less likely token, and for extraction that means a wrong value."

12. Quote: `Your test calls the model with the same review and asserts the summary equals a saved string.`
Problem: I wouldn't know what "review" means: a code review, or a product review being summarised. The word "asserts" and the mention of an expected string are fine, but the "review" noun is ambiguous.
Fix: Say "the same product review text" or "the same text".

13. Quote: `Is the model broken?`
Problem: The question is never answered directly. I have to infer from the later text that the answer is no.
Fix: Add a one-line answer to the problem section or the start of "The building block", such as "No. This is by design."

14. Quote: `Temperature controls how adventurous the sampling is` followed by `Higher: less likely tokens get picked more often.`
Problem: This is a weaker point. The lesson never says what temperature 0 does in terms of the sampling it describes, whether it turns sampling off or just makes it very strict. Without this, "lower" and "0" are not connected.
Fix: Add "At 0, the model almost always picks the top token."
