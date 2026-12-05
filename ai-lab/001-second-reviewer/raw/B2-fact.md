1. Quote: "so a chat's total cost grows exactly in step with its length."
Problem: This is wrong. Every turn resends all earlier turns, so the total cost over a chat grows faster than linearly, roughly with the square of the number of turns. Cost per message grows in step with history length, but total cost does not. "Exactly" is also too strong, because prompt caching, trimming and varying message lengths all change it.
Fix: "so each message costs more than the last, and a chat's total cost grows faster than its length (roughly quadratically if you resend everything)."

2. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: This is wrong. With prompt caching you still send the full prefix in every request. The cache only lowers the price and latency of processing a prefix the provider has already seen. It does not make the API stateful and does not remove the need to resend the history.
Fix: "Prompt caching makes a repeated beginning cheaper and faster to process, but you still have to send it every time."

3. Quote: "after fifty messages each reply is slower and costs ten times more" (The problem section)
Problem: "Ten times" is an invented number. The real multiple depends on message lengths. It could be much higher than 10x, or lower with caching, so the claim is not accurate as stated.
Fix: Say "noticeably slower and more expensive", or label the figure as an example, e.g. "(for example, ten times or more)".

4. Quote: "Quality: OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: This is a misattributed source. The Sources section shows the statement comes from Anthropic's Context windows documentation ("context rot"). It is not from OpenAI, and no OpenAI source is cited.
Fix: "Anthropic's documentation notes that as the token count grows, accuracy and recall degrade (context rot)."

5. Quote: "Time: longer answers to write before the first token (puzzle 3)."
Problem: This is garbled and technically wrong. A longer input does not mean longer answers. The delay comes from the model having to process more input tokens (prefill) before it can produce the first output token, so time to first token grows. The sentence is also not parallel to the other bullets.
Fix: "Time: more input tokens to process before the first output token appears, so time to first token grows (puzzle 3)."

6. Quote: "use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."
Problem: Minor, and I am unsure about it. RAG here means retrieving relevant old snippets from an external store, which is a different technique from "sliding window". It is not wrong, but RAG is not defined or introduced anywhere in the lesson, and this is a beginner course. A sliding window is also the same thing as "keep the last few turns", so the list repeats itself.
Fix: Define RAG in a few words (retrieve only the relevant old messages from storage), or remove it. Merge "sliding window" and "keep the last few turns" into one item.

7. Quote: "The model charges more for later messages in a chat" (option marked correct with *, second Check yourself question)
Problem: The option marked correct is wrong. Price per token is the same; later messages cost more because they contain more input tokens. The option's own feedback text says "The price per token is the same", which contradicts it being the correct answer. The option actually correct is the first one ("All earlier messages are sent and paid for again with every new one"), which is marked with its feedback ">> This is the real reason", not with *.
Fix: Move the * to "All earlier messages are sent and paid for again with every new one" and remove it from "The model charges more for later messages in a chat". Remove the "This is the real reason" feedback from the correct option. The feedback on the wrong option can stay.

8. Quote: "Answers get longer as the chat goes on >> Possibly, but the cost is mostly the growing input."
Problem: Unsure. Answers do not systematically get longer as a chat goes on. The feedback is hedged and mostly fine, but "Possibly" suggests the option might be partly right, which makes the question ambiguous. Output tokens also cost more per token than input tokens, so "mostly the growing input" is not guaranteed.
Fix: Reword the feedback: "Answer length does not systematically grow. The growing cost comes from resending all earlier messages as input."

9. Quote: "The Messages API used here is stateless: it does not automatically supply prior turns to a new request." together with the takeaway "The Messages API example is stateless".
Problem: This is accurate. I am listing it only because the first Check yourself answer, "Earlier turns are not automatically included in this request", also matches the source and is correct. No change is needed. One small point: the cited quote ("you always send the full conversational history to the API") is attributed to the Working with the Messages API page, which is consistent with the lesson.
Fix: None.

10. Quote: "the context window is "a 'working memory' for the model""
Problem: Unsure, and I could not verify it without tools. The wording of this quote and of the "context rot" quote should be checked against the live Anthropic page, since the docs have been reorganised and the exact text may have changed. The URL paths (docs.anthropic.com/en/docs/build-with-claude/...) may also now redirect.
Fix: Check both quotes and both URLs against the current Anthropic docs before publishing.

11. Quote: "Everything in one request, plus the answer the model writes, must fit in the **context window**"
Problem: Mostly correct, but incomplete. On some models and settings, extended-thinking tokens also count toward the window. This is a minor point and not an error for a beginner lesson.
Fix: Optional: "...plus the answer the model writes (including any thinking tokens)".

12. Quote: "Windows are large now, but three things grow with every message:"
Problem: Minor. "Windows are large now" is vague and time-dependent. It is not wrong.
Fix: Optional: "Windows can hold hundreds of thousands of tokens, but..." (and mark any exact figure as an example).
