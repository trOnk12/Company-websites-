1. Quote: "so a chat's total cost grows exactly in step with its length."
Problem: Wrong. Each turn re-sends all earlier tokens, so total cost over a chat grows faster than linearly (roughly quadratically in the number of turns). Cost per message grows in step with history length, not total cost. "Exactly" is also too strong, since caching, output tokens and trimming change it.
Fix: "so each message costs more than the last, and a chat's total cost grows faster than its length (roughly with the square of the number of turns) unless you trim or cache."

2. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: Wrong. With prompt caching you still send the full prompt on every request. Caching only lets the provider reuse its processing of an identical prefix, billed at a lower rate. The cached prefix also still counts toward the context window.
Fix: "Prompt caching makes a repeated beginning cheaper and faster to process, but you still send it every time and it still counts toward the window."

3. Quote: "after fifty messages each reply is slower and costs ten times more."
Problem: An unsupported specific number presented as fact. The multiple depends on message lengths, and after fifty turns a full-history request would carry roughly fifty times the input of the first, not ten.
Fix: "costs many times more" or label it as an invented example figure.

4. Quote: "*The model charges more for later messages in a chat >> The price per token is the same; there are just more tokens per request."
Problem: The option marked correct is wrong. The feedback text on that same option says the price per token is the same, which contradicts it. The option that is actually correct is "All earlier messages are sent and paid for again with every new one", which is currently unmarked and carries the feedback "This is the real reason."
Fix: Mark "All earlier messages are sent and paid for again with every new one" with `*` and remove the `*` from "The model charges more for later messages in a chat". Move the "price per token is the same" feedback onto that option, and drop "This is the real reason" from the correct one.

5. Quote: "Quality: OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: Misattribution. The Sources section attributes this to Anthropic's Context windows page ("As token count grows, accuracy and recall degrade, a phenomenon known as context rot"). The lesson names OpenAI.
Fix: "Anthropic's docs note that as token count grows, accuracy and recall degrade (they call it context rot)."

6. Quote: "**Time:** longer answers to write before the first token (puzzle 3)."
Problem: Wrong cause. Time to first token grows because there is more input to process before generation starts, not because of longer answers. Answer length affects total time after the first token, not time to first token.
Fix: "**Time:** more input to process before the first token appears (puzzle 3), so each reply starts later."

7. Quote: "use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."
Problem: Mild category error. RAG (retrieval-augmented generation) is a way to fetch relevant material into a request, not a policy for trimming a chat history. It is listed as if it were the same kind of option as a sliding window. Not strictly false, but misleading. I am less sure about this one.
Fix: Remove RAG from the list, or say "or retrieve only the relevant old messages (a form of RAG)".

8. Quote: "Everything in one request, plus the answer the model writes, must fit in the **context window**"
Problem: Not an error, but worth checking. This is correct for the standard context window. Some APIs and models have separate input and output limits, and extended thinking tokens also count. I am unsure whether this is worth a change.
Fix: Optional, e.g. "(input, output and any thinking tokens)".

9. Quote: "the model's working memory for that request" and the takeaway "The Messages API example is stateless"
Problem: Minor. The sources say the Messages API is stateless, not just "the example". The summary says "Both come from one fact about the API." Wording is inconsistent, and the page's "A brilliant consultant who keeps your file on their desk between calls" analogy contradicts the stateless point.
Fix: Say "The Messages API is stateless". Change the analogy to a consultant with no memory of earlier calls, who must be handed the whole file each time. That also fits the "thicker file takes longer to read" idea.

10. Quote: "Why does the bot forget ... ::*Earlier turns are not automatically included in this request||The model's context window was full after one message ... ::Stateless: send what it should know."
Problem: No factual error. For completeness, the first question's feedback strings include a trailing ">> s2" on all wrong options, which is a format reference, not content. Nothing to fix.
Fix: None.

Checked and fine: the Anthropic quote "The Messages API is stateless, which means that you always send the full conversational history to the API", the "working memory" and "context rot" quotes (assuming the pages say that), and the third quiz item (context window vs stored conversation).
