1. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: This contradicts the lesson's main point, which is that you must send the whole history every time. "Prompt caching" is also never taught. A beginner would conclude they can stop sending old messages.
Fix: "Prompt caching (an optional feature) makes a repeated beginning cheaper and faster to read, but you still have to send it every time." Or cut the sentence, or define it in one line first.

2. Quote: "so a chat's total cost grows exactly in step with its length"
Problem: This is wrong, and it conflicts with the problem section's "costs ten times more" after fifty messages. Each turn resends everything, so the total cost grows faster than the length (roughly with its square). "Exactly in step" also reads as a straight-line claim, which the lesson never supports.
Fix: "so each message costs more than the last, and the chat's total cost grows faster than its length."

3. Quote: "Time: longer answers to write before the first token (puzzle 3)."
Problem: The sentence is garbled. Puzzle 3 taught time to first token. The cause here is a longer input to read before the first token, not longer answers to write. "Answers" also clashes with the Quality bullet.
Fix: "Time: the model must read a longer input before it writes the first token (puzzle 3)."

4. Quote: "use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter"
Problem: "Sliding window" and "RAG" are never explained. The list also mixes two different kinds of thing. "Sliding window" means the same as "keep the last few turns", and RAG is a separate technique that fetches outside text. A beginner doesn't know whether these are four options or five.
Fix: Remove "RAG" (or give it a one-line definition). Say "keep only the last few turns (a sliding window)".

5. Quote: "The Messages API example is stateless" (takeaway), against "The Messages API used here is **stateless**" (body)
Problem: "Example" does not fit an API and is not used anywhere else. "Used here" and "example" suggest only this one case is stateless. It is unclear whether the statelessness is a general fact or only about this tutorial's calls.
Fix: Use one wording in both places, such as "The Messages API is stateless."

6. Quote: "This interface property says nothing about provider logging or data retention."
Problem: Privacy and logging come up with no setup. Nothing before this raised them. A beginner will wonder whether the provider stores their data. The third quiz option ("forgets on purpose to protect privacy") then looks half-supported.
Fix: Remove the sentence, or add a clause: "Stateless means the model doesn't carry your earlier messages into a new request. Separately, the provider may still log requests, which is a different topic."

7. Quote: "the model's working memory for that request"
Problem: "Working memory" is used as if it were everyday vocabulary. The analogy section then uses a file on a desk, which is a different picture. A beginner could read "working memory" as the model remembering things between calls, the very thing the lesson says it doesn't do.
Fix: "the most text, counted in tokens, that the model can look at in one request, both what you send and the answer it writes."

8. Quote: "Windows are large now, but three things grow with every message"
Problem: It is not clear what "windows are large" means, and "three things grow" is not what happens. The window size does not grow. The amount you send grows. Also, "large" is given no number or example.
Fix: "Windows are big, but your request grows with every message, and three things grow with it:" Add a labelled example size, such as "(example: a window of 200,000 tokens)".

9. Quote: "OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: The source list cites Anthropic, not OpenAI, and the quote ("context rot") comes from the Anthropic page. A beginner is told one vendor and shown another. "Recall" and "degrade" are also used without explanation.
Fix: "Anthropic's docs note that as the number of tokens grows, the model's accuracy and its ability to find earlier details get worse ('context rot')."

10. Quote: "A brilliant consultant who keeps your file on their desk between calls."
Problem: The analogy contradicts the lesson. In the lesson the model keeps nothing between requests, and your app has to send the history. In the analogy the consultant keeps the file, so the consultant does the remembering. It teaches the opposite of "stateless". Also, "Every time you call, you just ask your next question" describes what the lesson says goes wrong.
Fix: Rewrite it so the caller carries the file: "A consultant with no memory of you. Every call, you hand over the whole file again, and they read it from the top. A thicker file takes longer to read, costs more of their time, and eventually they skim."

11. Quote: Quiz 2, "*The model charges more for later messages in a chat" marked correct
Problem: The correct answer is wrong. The feedback on the same option says "The price per token is the same; there are just more tokens per request," and the real reason, "All earlier messages are sent and paid for again with every new one," is not marked correct. The stars are on the wrong options.
Fix: Move the `*` to "All earlier messages are sent and paid for again with every new one". Make the feedback for "The model charges more for later messages" read "The price per token is the same; there are just more tokens per request."

12. Quote: Quiz 2, "Answers get longer as the chat goes on >> Possibly, but the cost is mostly the growing input."
Problem: Nothing in the lesson says answers get longer, so "Possibly" gives the beginner nothing to reason from. The question asks why input usage grows, and answer length is not input.
Fix: "Answers are input too >> Answers are output. Input usage is what you send, and that is the growing history."

13. Quote: Quiz 1, "The model's context window was full after one message >> One message is tiny; the earlier one wasn't in the request."
Problem: "One message is tiny" is an assumption the lesson doesn't state. The point is that the window was not the issue. A beginner could also see "the window was full" as a plausible cause of forgetting.
Fix: "The window was nowhere near full, because one message is far below its size. The earlier message just wasn't in the request."

14. Quote: Quiz 1, "The model forgets on purpose to protect privacy >> The app chose which prior information to include."
Problem: The feedback does not answer the option. A wrong pick about privacy gets an answer about the app's choice, which doesn't follow from "forgets on purpose". It also touches the privacy sentence in point 6.
Fix: "The model isn't choosing to forget. Statelessness is how the API works, and the app decides what to send."

15. Quote: Quiz 3, "What's the difference between the context window and the conversation your app stores?" and its feedback ">> That's the two swapped. >> the-building-block"
Problem: "The conversation your app stores" was never taught. The lesson never says the app keeps a full record. A beginner doesn't know what the app stores, or where.
Fix: Add to the lesson: "Your app keeps the full chat (a list of messages in your own code or database). For each request, you choose which part of it to send." Also, a feedback line should explain, not just say "swapped".

16. Quote: Quiz hints, "Stateless: send what it should know." and "A longer input carries more tokens."
Problem: These are fine in themselves but lean on "stateless" before the learner has had much practice with it.
Fix (low priority): Keep, or add "(stateless = the model keeps nothing between requests)".

17. Quote: "Your fix sends the whole chat each time, and after fifty messages each reply is slower and costs ten times more."
Problem: "Ten times" is an unexplained number. It is not labelled as an example, and the later text says cost grows "exactly in step". The two statements disagree.
Fix: "(for example, ten times more)" and make the later wording match.

18. Quote: the ```diagram context``` block under "See it"
Problem: I cannot see what it shows. If it depends on terms the lesson never taught, I would be lost. I am not sure about this one.
Fix: Make sure the diagram labels use "request", "context window" and "stored conversation" exactly as the text defines them.
