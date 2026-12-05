1. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: This is a new term that is never defined. It also contradicts the lesson, which says the API is stateless and everything must be sent every time. A beginner will conclude that caching means you stop sending the beginning. It also sits in the same bullet as "grows exactly in step".
Fix: Remove it, or say: "Prompt caching (an optional feature) makes a repeated beginning cheaper and faster to process, but you still send it every time."

2. Quote: "so a chat's total cost grows exactly in step with its length."
Problem: This is wrong, and it contradicts the puzzle 4 problem statement. Each turn resends all the earlier messages, so total cost grows faster than the length (roughly with its square). "Exactly in step" implies a straight line. The intro's "ten times more" is never explained either.
Fix: "each message costs more than the last, so the chat's total cost grows faster than its length."

3. Quote: "Time: longer answers to write before the first token (puzzle 3)."
Problem: This is garbled. The delay comes from a longer input to read before the first token appears, not from longer answers. Puzzle 3 taught time to first token, not that connection. A beginner cannot tell what "longer answers to write" refers to.
Fix: "Time: the model must read a longer input before it writes the first token, so time to first token (puzzle 3) gets longer."

4. Quote: "So long chats need a policy: use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."
Problem: "Sliding window" and "RAG" are undefined jargon. "Sliding window" is also just the same as "keep the last few turns". The same sentence lists them as separate options. RAG has not been taught anywhere in puzzles 0-3.
Fix: Delete "a sliding window or RAG,", or define each in one line. Keep three plain options: keep the last few turns, summarise old ones, drop what doesn't matter.

5. Quote: "Quality: OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: The Sources section credits Anthropic, not OpenAI, for this claim. The attribution is wrong. A strict reader will notice the mismatch. "Recall" is also unexplained.
Fix: "Anthropic's docs note..." and add a short gloss like "the model gets worse at finding details in a very long input".

6. Quote: "The Messages API example is stateless" (takeaway) versus "The Messages API used here is **stateless**" (body)
Problem: "Messages API" is never introduced. Puzzle 2 was a "first API call", and the lesson doesn't say this is that same call. "Stateless" is bolded but never defined plainly. A beginner may not connect it to "the server keeps nothing between calls".
Fix: Add a sentence like "Stateless means the server keeps nothing between calls: each request stands alone." Say that this is the same call you made in puzzle 2.

7. Quote: "This interface property says nothing about provider logging or data retention."
Problem: This is a sudden aside about logging and retention that is not connected to the lesson. It raises a worry (does the provider keep my data?) without answering it. It also relates to the wrong quiz option "protect privacy".
Fix: Delete it, or move it to a short note.

8. Quote: "the context window: the model's working memory for that request, measured in tokens."
Problem: This is a new term and an analogy ("working memory") that sits close to the opposite claim, that the model remembers nothing (the title is "It remembers nothing"). "Working memory" suggests a persistent store. "Windows are large now" is a vague claim with no number, and nothing says what happens when the limit is exceeded. The problem statement says "after fifty messages", yet the lesson never says whether fifty messages would even fit.
Fix: State it plainly: "the context window is the maximum number of tokens the model can take in one request, input plus answer. If you go over, the request fails or must be cut." Give a labelled example number.

9. Quote: "A brilliant consultant who keeps your file on their desk between calls. Every time you call, you just ask your next question."
Problem: The analogy contradicts the lesson. The lesson says the API is stateless and you must resend everything. A consultant who keeps the file between calls is exactly a stateful system, where you send nothing. The only part that fits is "a thicker file takes longer to read". It also is not a sentence (no verb).
Fix: Use an analogy for a stateless call: "A consultant with total amnesia who forgets you after every call. Each time you call, you must hand over the whole file of past notes first. A thicker file takes longer to read and costs more of their time, and they eventually skim."

10. Quote: "Why does the bot forget the device the user just named?::*Earlier turns are not automatically included in this request||The model's context window was full after one message >> One message is tiny; the earlier one wasn't in the request. >> s2||..." and "The model forgets on purpose to protect privacy >> The app chose which prior information to include."
Problem: The feedback for the privacy option does not respond to the option. Its text "The app chose which prior information to include" is awkward, and it is not what the lesson says. The fuller issue is that the first-question wrong feedback uses the same "s2" and "s3" tags that the lesson never explains. This is a format code, so I'll ignore it unless it shows to the learner. Also the second option ("context window was full") is plausible to a beginner, because "windows are large now" is not quantified.
Fix: For the privacy option: "No. The model never saw the earlier message because your app didn't send it."

11. Quote (question 2): "Why does input usage grow?::All earlier messages are sent and paid for again with every new one >> This is the real reason. >> s3||*The model charges more for later messages in a chat >> The price per token is the same..."
Problem: The correct-answer markers are on the wrong options. The `*` is on "The model charges more for later messages", which is false and is refuted by its own feedback. The true option, "All earlier messages are sent and paid for again", has no `*` and its feedback says "This is the real reason". A learner who picks the right answer is told it's wrong, or the key is simply inverted.
Fix: Move the `*` to "All earlier messages are sent and paid for again with every new one" and give the "charges more" option a wrong-pick feedback. Also the third option's feedback ("Possibly, but...") is vague. It should say plainly that answer length isn't the main cause.

12. Quote (question 2): "Why does input usage grow?" and hint "A longer input carries more tokens."
Problem: "Input usage" is undefined. Earlier text says "input tokens" and "cost". Mixing "usage", "cost" and "tokens" is confusing. The hint gives away that the answer is about input, which is fine, but the question should use the lesson's term.
Fix: "Why does the number of input tokens per request grow as the chat goes on?"

13. Quote (question 3): "What's the difference between the context window and the conversation your app stores?"
Problem: "The conversation your app stores" is not in the lesson. The lesson never says that your app should keep the chat history. It only says what you must send. The answer "the stored conversation is all of it" is therefore not derivable from the text. Also the wrong-option feedback points to "the-building-block", an unexplained link tag.
Fix: Add a sentence to the lesson: "Your app keeps the full chat history. For each request it chooses what part of it to send, and the context window is the limit on that part." Then the question follows from the text.

14. Quote: "Your first version sends only the user's latest message... Your fix sends the whole chat each time, and after fifty messages each reply is slower and costs ten times more. What's going on?"
Problem: "ten times more" is an unlabelled made-up number. The lesson never shows how it was reached or what it is relative to. "Fifty messages" and the diagram `context` appear before any term is taught. The diagram block is empty in the text, so I can't tell what it shows.
Fix: Label it as an example ("say, roughly ten times more") and tie it to the cost bullet.

15. Quote: "Everything in one request, plus the answer the model writes, must fit in the context window"
Problem: Puzzle 1 covered tokens, but not that the answer counts toward the same limit. This is a jump. The step "the answer also uses up window space" is never explained, and nothing in the quiz tests it.
Fix: Add one sentence: "The model's answer also takes up room in the window, so leave space for it."

16. Quote: "Your chatbot answers the first question well, then forgets it on the second. Or it remembers everything, and each message gets slower and more expensive. Both come from one fact about the API."
Problem: The summary says "Both come from one fact" and promises "here's what your app must send, every time". The lesson never actually states in one place what to send (system instructions, earlier turns, new message). "Everything in one request" is the nearest, and it is vague. A beginner never sees what a request looks like with a history in it.
Fix: Add a small example showing the list of messages (user, assistant, user) that is sent on turn 2.

Not sure about: the `>> s2`, `>> s3` and `>> the-building-block` tags. If they are routing codes the platform handles, they are fine. If they display, they are noise.
