1. Quote: "so a chat's total cost grows exactly in step with its length."
Problem: This contradicts the lesson's own example. The input is resent every turn, so total cost grows faster than length (roughly with the square of the number of messages). "Exactly in step" suggests a straight line. The takeaway also says each message costs more, which sits badly with "in step". It is also unclear whether "cost" means per message or for the whole chat.
Fix: "each message costs more than the last, so a chat's total cost grows faster than its length."

2. Quote: "Prompt caching makes a repeated beginning cheaper and faster to read, so you no longer send it."
Problem: "Prompt caching" is never taught before this point. The "so you no longer send it" part is also wrong or at least misleading. You still send the repeated beginning, and caching only makes reading it cheaper. This contradicts "the caller supplies whatever prior context this turn needs". A beginner would think they can skip resending history.
Fix: Cut it, or write: "Prompt caching (an optional feature, not covered here) makes a repeated beginning cheaper and faster to read, but you still send it every time."

3. Quote: "Time: longer answers to write before the first token (puzzle 3)."
Problem: This is garbled. The cost is a longer input to read before the first token, not "longer answers to write". It also reads as if the answer gets longer. Puzzle 3 taught time to first token, and it is not clear that a longer input delays it.
Fix: "Time: the model must read a longer input before it can write the first token (puzzle 3), so each reply starts later."

4. Quote: "OpenAI notes that as the token count grows, accuracy and recall degrade."
Problem: The Sources section quotes Anthropic's Context windows page, not OpenAI. Also "recall" is jargon for a beginner, and "context rot" appears in the source but not in the lesson.
Fix: Attribute it to Anthropic, and say "the model gets worse at finding and using details in a very long input".

5. Quote: "use a sliding window or RAG, keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."
Problem: "Sliding window" and "RAG" are not taught. They are mixed in with the plain options, and "sliding window" is the same thing as "keep the last few turns". The beginner has no idea what RAG is.
Fix: Remove both terms, or define each in one sentence. A plain list works: "keep the last few turns, replace old ones with a short summary, or drop what doesn't matter."

6. Quote: "The Messages API example is stateless" (takeaway) versus "The Messages API used here is **stateless**"
Problem: "Stateless" is defined only by explanation ("does not automatically supply prior turns"). The takeaway's "example" wording is odd. The analogy contradicts the definition, as the next item shows. The term "Messages API" was not named in puzzles 0-3, which only said "first API call". It is probably the same call, but the lesson does not say so.
Fix: Add "(the same call you made in puzzle 2)", and use the same wording in the takeaway and the body.

7. Quote: "A brilliant consultant who keeps your file on their desk between calls. Every time you call, you just ask your next question."
Problem: The analogy contradicts the lesson. A stateless API keeps nothing between calls, and the app must send the whole history. In the analogy the consultant keeps the file and you send nothing, which is the opposite. It teaches the wrong mental model. The last sentence (thicker file, slower, costs more, skim) only fits if you hand over the file each time.
Fix: Use a consultant with no memory and no file. "Every call, you hand them the whole file again. They read it from the top, then answer. A thicker file takes longer to read and costs more of their time, and eventually they skim. They keep nothing afterwards."

8. Quote: "Your fix sends the whole chat each time, and after fifty messages each reply is slower and costs ten times more."
Problem: "Ten times" is a made-up number that is not labelled as an example. The closing question "What's going on?" has no answer shown nearby, because the lesson relies on the diagram.
Fix: "…costs many times more (for example, ten times)", then point to the explanation below.

9. Quote: "```diagram context\n```"
Problem: The diagram block is empty in the text I can see. If it does not render, "See it" shows nothing and the problem is never connected to the building block. I am unsure whether this is a real gap or just an authoring placeholder.
Fix: Add a one-line caption saying what the diagram shows, for example "Request 1 holds 1 message. Request 2 holds 3. Request 3 holds 5."

10. Quote: "Everything in one request, plus the answer the model writes, must fit in the **context window**: the model's working memory for that request, measured in tokens. Windows are large now, but three things grow with every message:"
Problem: "Working memory" is a second memory metaphor. It sits next to "remembers nothing" and "stateless", so a beginner may think the model remembers inside the window. It is never said what happens when the limit is exceeded (error? truncation?). The word "tokens" was taught, but not that input and output are counted together. The quiz option "context window was full after one message" is later shown as tiny, but the lesson never gives a size.
Fix: Add "the maximum number of tokens one request, input plus answer, can hold. If you go over, the request fails or must be cut." Give one example size labelled as an example.

11. Quote (quiz 2): "*The model charges more for later messages in a chat >> The price per token is the same; there are just more tokens per request." and "All earlier messages are sent and paid for again with every new one >> This is the real reason."
Problem: The marked-correct option is the wrong one. The lesson says "you pay for all the input tokens again, every turn", so "All earlier messages are sent and paid for again" is the correct answer, and its own feedback says "This is the real reason". The `*` is on the option whose feedback says the price per token is the same. Also, the question says "input usage grow", while the options talk about charging.
Fix: Put `*` on "All earlier messages are sent and paid for again with every new one", and put the feedback "The price per token is the same; there are just more tokens per request" on the "charges more" option.

12. Quote (quiz 1): "The model's context window was full after one message >> One message is tiny; the earlier one wasn't in the request."
Problem: "One message is tiny" assumes the learner knows window sizes, which the lesson never gave. Also "The model forgets on purpose to protect privacy >> The app chose which prior information to include." This feedback is confusing, since the app did choose, but it does not say why privacy is not the reason. The hint "Stateless: send what it should know" is a command, not a hint.
Fix: Feedback for the first: "A window holds far more than one message; the earlier message simply wasn't sent." Feedback for the second: "Nothing is being hidden; the API just doesn't carry earlier turns unless you send them."

13. Quote (quiz 1 option): "Earlier turns are not automatically included in this request"
Problem: It restates the lesson, but "automatically" is unclear to a beginner. The lesson never says the app, not the API, builds the list of messages each time, so "your code's decision" in the policy paragraph comes out of nowhere.
Fix: Add one sentence in the building block: "Your code keeps the list of messages and sends it with each request."

14. Quote (quiz 3): "What's the difference between the context window and the conversation your app stores?"
Problem: The lesson never mentions "the conversation your app stores". The idea that the app keeps a record is never introduced, and "all of it" is vague. The feedback "That's the two swapped" is also fine, but the link `the-building-block` is not in the lesson as an anchor I can see. I am unsure whether that link works.
Fix: Introduce the stored conversation in the building block (see item 13) and make the answer "The window is how much one request can hold; your stored history can be longer and you choose which part to send."

15. Quote: "Your chatbot answers the first question well, then forgets it on the second. Or it remembers everything, and each message gets slower and more expensive. Both come from one fact about the API."
Problem: The summary says "forgets it on the second", but the problem section is about forgetting the device named one message earlier, which is the same idea, so this is consistent. However "Here's what your app must send, every time" suggests a precise answer that the lesson never gives. The lesson never states "send the full list of earlier messages plus the new one".
Fix: Add a sentence: "Each request contains every earlier user message and every earlier answer, then the new question."

16. Quote: "Quality: ... accuracy and recall degrade." and "so trim, summarise or drop old turns on purpose" (takeaway)
Problem: "Turns" is used without definition. A "turn" appears in "prior turns" and "drop old turns". The lesson also mixes "messages", "turns" and "chat".
Fix: Define once: "a turn is one message from the user or one answer from the model", and then use one word.

Overall: items 7, 11, 2 and 1 are the most serious. 7 teaches the opposite of the lesson, 11 marks the wrong answer as correct, and 2 and 1 give false or misleading claims about caching and cost.
