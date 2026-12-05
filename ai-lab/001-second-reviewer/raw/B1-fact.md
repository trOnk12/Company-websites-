1. Quote: "so a chat's total cost grows exactly in step with its length."
Problem: Wrong. Each turn resends all earlier turns, so total input cost over a chat grows roughly with the square of the number of turns (quadratic), not linearly. Per-message cost grows roughly in step with history length. This also conflicts with the problem statement's claim that after fifty messages each reply "costs ten times more", which is an unsupported number (see item 2).
Fix: "so each message costs more than the last, and a chat's total cost grows faster than its length (roughly with the square of the number of turns)."

2. Quote: "after fifty messages each reply is slower and costs ten times more"
Problem: An invented, unsupported figure. The multiple depends on message length, the model, caching and so on. It could be well over or under ten times.
Fix: "each reply is slower and costs much more than the first", or label the number as an example ("for example, many times more").

3. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: Wrong. With prompt caching you still send the full prompt, including the repeated prefix, in every request. Caching only reduces the cost and latency of processing the cached prefix. Cached tokens are billed at a reduced rate (and cache writes cost extra), not for free. The API remains stateless.
Fix: "Prompt caching makes a repeated beginning cheaper and faster to process, but you still send it every time."

4. Quote: "**Time:** longer answers to write before the first token (puzzle 3)."
Problem: Garbled and wrong. Longer input does not mean longer answers. Time to first token rises because there is more input to process (prefill) before the first output token. Longer answers affect total generation time, not time to first token.
Fix: "**Time:** more input to read before the first token appears (puzzle 3), so time to first token increases."

5. Quote: "**Quality:** OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: Misattributed. The quoted claim ("As token count grows, accuracy and recall degrade, a phenomenon known as context rot") comes from the Anthropic context windows documentation, as the Sources section itself says. It is not from OpenAI.
Fix: "Anthropic's docs note that as token count grows, accuracy and recall degrade (they call it context rot)."

6. Quote: "use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."
Problem: Mostly OK, but RAG is listed as a trimming policy without explanation. It is retrieval of relevant older material, not a way of trimming. It is also not defined for a beginner and is a different technique from "sliding window". Minor, and I am not sure whether it counts as an error.
Fix: Drop "or RAG", or explain it ("retrieve only the relevant older messages").

7. Quote (quiz 2): "*The model charges more for later messages in a chat >> The price per token is the same; there are just more tokens per request."
Problem: The option marked correct is wrong. The price per token does not change with a message's position in a chat. The feedback text on the same option contradicts the marking. Meanwhile "All earlier messages are sent and paid for again with every new one >> This is the real reason." is the actually correct answer and is not marked.
Fix: Put the `*` on "All earlier messages are sent and paid for again with every new one", and remove it from "The model charges more for later messages in a chat". Give the wrong-pick feedback to the latter ("The price per token is the same; there are just more tokens per request.") and drop the "This is the real reason" feedback from the correct option.

8. Quote (quiz 1): "The model's context window was full after one message >> One message is tiny; the earlier one wasn't in the request."
Problem: Not a factual error, but the feedback is unclear. The first option is correct and is marked with `*`. The feedback on the wrong options is fine. No fix needed beyond checking the format (confident only that the marking is right).

9. Quote (quiz 3): "*The context window is what one request holds, while the stored conversation is all of it"
Problem: Mostly correct but imprecise. The context window is a limit on how many tokens one request (input plus output) can hold. It is not what a request "holds". Also, the stored conversation is whatever the app chooses to save, which may be more than what is sent. Minor and not an outright error.
Fix: "The context window is the limit on what one request can hold (input plus answer), while the stored conversation is the app's full record."

10. Quote: "Windows are large now, but three things grow with every message"
Problem: Slightly loose. Context window size does not change with each message. What grows is the request size. Probably fine as written, but I am unsure whether a strict reader would flag it.
Fix: None needed, or "but three things get worse as the chat grows".

11. Quote (takeaway): "The Messages API example is stateless: the caller supplies whatever prior context this turn needs."
Problem: "example" is odd. The Messages API itself is stateless, as the lesson body says. Minor wording issue, not a factual error.
Fix: "The Messages API is stateless: ..."

12. Quote (Sources): the quoted Anthropic Messages API sentence ("The Messages API is stateless, which means that you always send the full conversational history to the API.")
Problem: I cannot verify the exact wording against the live docs. Quotes in Sources should be checked verbatim. I am unsure, so no confident error.
Fix: Verify the exact text on the page before publishing.
