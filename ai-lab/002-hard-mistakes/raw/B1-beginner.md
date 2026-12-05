1. Quote: `"Great" 60%, "Good" 30%, "Fine" 20%`. Right before it, the lesson says a probability is "a share of 100%". These numbers add up to 110%, so the example contradicts the definition. Fix: use numbers that sum to 100, such as 60 / 30 / 10. Label them as made-up example numbers.

2. Quote: "Once a different token is picked, the model steers back to the likely path within a few tokens." This is a new claim with no explanation, and it appears from nowhere. I can't tell how the model "steers back". It also seems to clash with the point of the lesson: if outputs steer back, why do whole summaries differ between runs? Fix: delete it, or add a step explaining it. If you keep it, say that each new token is chosen from fresh probabilities that depend on the text so far.

3. Quote: "Ask for a strict take (high temperature) ... Ask for a free one (low temperature)". The analogy is backwards. The lesson says high temperature gives more varied output and low temperature gives more predictable output. Here high temperature gives "nearly the same performance every night". Fix: strict take = low temperature, free take = high temperature.

4. Quote: "use a low temperature when the chosen model supports it." followed later in the same paragraph by "Every current model accepts a temperature parameter." These two sentences contradict each other. If every model accepts it, the "when supported" caveat is pointless. Fix: remove one of them, or say which is true.

5. Quote: "even at temperature 0, results aren't fully deterministic". The lesson never says what temperature 0 means or what the scale is (is 0 the lowest? is there a maximum?). It never says that 0 means "always take the most likely token". So I can't see why 0 would still give different answers, since "always the top token" sounds deterministic. This is the central surprise of the lesson, and it is only asserted by quoting the docs. Fix: say that temperature runs from 0 upward. Say that 0 means almost always the top token. Then give one plain reason it still varies, for example tiny differences in how the servers compute things.

6. Quote: "does not promise identical outputs across runs, model revisions or serving configurations". "Model revisions" and "serving configurations" are not taught in puzzles 0-3. Fix: explain them in one phrase each, or cut them down to "the provider may change the model or its servers".

7. Quote: `Yes, because temperature 0 always picks the single most likely token >> Anthropic's docs say even at 0 the results won't be fully deterministic.` The lesson never says whether temp 0 picks the top token, so I can't tell why this option is wrong. The feedback only cites the docs and does not address the claim in the option. Fix: after adding the missing step (problem 5), give feedback such as "Even when it aims for the top token, tiny differences between runs can still change the output."

8. Quote: "Your app extracts a date and an amount from a receipt photo." I know nothing about sending photos to the model, and puzzles 0-3 never covered images. Fix: use plain text, for example "from a receipt's text".

9. Quote: `It does: higher temperature makes the model read the receipt less carefully.` The lesson says only "sometimes less accurate". It never says the model "reads carefully", and that framing is misleading, since temperature is about choosing among tokens. Fix: "It does: with higher temperature the model sometimes picks a less likely token, so the answer may vary or be wrong."

10. Quote: "Sampling is choosing the next token at random by likelihood". The lesson never says the choice is "random". It says only "one is chosen by sampling. Usually the likely one; sometimes not." The quiz uses a word and idea the text never gave. Fix: in the building block, say that sampling means a weighted random pick, like a weighted dice roll: likely tokens come up more often, but not every time.

11. Quote: "For brainstorming, compare settings on representative examples." It never says which direction brainstorming wants (higher temperature?). I also don't know what "representative examples" means or how to compare. Fix: "For brainstorming, try a higher temperature and compare a few settings on sample inputs."

12. Quote: "Test what must be true: valid JSON, the required fields present". JSON output, required fields and structured output were not taught in puzzles 0-3. Fix: give a short example in plain terms, or say these checks apply when you asked the model for structured output.

13. Quote: "keep a set of example inputs and check the answers in bulk." I don't know who or what checks the answers, or how to do it in bulk. This is a missing step. Fix: one sentence, for example "run each input several times and count how often the properties hold".

14. Quote: "Is the model broken?" The lesson never answers it directly. A beginner has to infer "no, this is normal sampling". Fix: add one line after the building block, such as "No. The flip comes from sampling. Your test expects one fixed string, but the model can return different ones."

15. Quote: "A jazz musician playing a standard." "A standard" is jargon for a beginner. The analogy also doesn't say what the notes, the odds or the sampling map to, so it only covers the temperature knob. Fix: use "a well-known song", and map the musician's choices to token choices.

16. Quote: "(the same input always giving the same output)". "Deterministic" first appears in the summary and takeaway, and the definition arrives only after the word has been used. Fix: define it at first use, or use plain words in the frontmatter.
