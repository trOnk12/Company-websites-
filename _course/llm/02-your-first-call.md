---
title: Your first call
short: Request and response
summary: Puzzle 1 said the model works in tokens. Now one real call, so everything after it has something concrete to stand on: what your app sends, what comes back, and the three numbers that matter in the response.
takeaway: A call to a model is one HTTP POST: a model name, max_tokens (the most it may write), and messages, a list of turns each marked user or assistant. The response holds the continuation, a stop_reason (end_turn when it finished, max_tokens when it was cut off), and usage: the input and output tokens you pay for. Output tokens cost more than input ones, and each one takes time to generate.
---

## The problem

You know the model continues text and counts in tokens. But what does the request look like, in code you could write with OkHttp? And what comes back besides the answer?

## See it

```diagram firstcall
```

## The building block

A call to Anthropic's Messages API is one HTTP POST with a JSON body (shown slightly simplified):

```json
{
  "model": "MODEL_NAME",
  "max_tokens": 300,
  "messages": [
    { "role": "user", "content": "Summarise this review: …" }
  ]
}
```

- **model**: which model to use, a name from the provider's docs.
- **max_tokens**: the most tokens the answer may have.
- **messages**: the conversation as a list of **turns**, each marked `user` (your side) or `assistant` (the model's earlier answers). Puzzle 4 shows why that list matters.

The response, also JSON:

```json
{
  "content": [ { "type": "text", "text": "Short battery life, great screen." } ],
  "stop_reason": "end_turn",
  "usage": { "input_tokens": 312, "output_tokens": 9 }
}
```

Three things to read every time:

- the text in `content`;
- **stop_reason**: `end_turn` means the model finished; `max_tokens` means it was cut off at your limit, mid-sentence;
- **usage**: the input and output tokens of this call. For a service that charges per token, multiply each count by the corresponding rate for the chosen model. The response gives the counts. Look up the rates separately. For example, at $2 per million input tokens and $8 per million output tokens, 312 input tokens cost more in total than 9 output tokens. The input count is much larger.

## The analogy

A telegram service counts the words you send and the words in the reply. Its price list tells you the rates. You state the maximum reply length up front, and if the reply hits it, it stops, mid-sentence.

## Check yourself

- The response's stop_reason is `max_tokens`. What happened?::*The answer was cut off at the limit you set||The model finished its answer normally >> That's end_turn; max_tokens means it hit your limit. >> s3||The request had too many input tokens >> That's a different error; this is about the answer's length. >> s3::Cut off at your limit.
- A call used 312 input and 9 output tokens. Can you tell which costs more per token?::*Check the price for each kind of token on the chosen model||Input is more expensive because the call used more of it >> The number used doesn't determine the rate per token. >> s4||Both kinds cost the same because the response reports both >> The response reports counts. The rate table can price the two kinds differently. >> s4::You need the model and rate table as well as the counts.
- What's the difference between a `user` turn and an `assistant` turn?::*A user turn is your side of the conversation, while an assistant turn is the model's earlier answer||A user turn is the model's earlier answer, while an assistant turn is your side >> That's the two swapped. >> the-building-block::Your side vs the model's.

## Sources

- [Anthropic: Messages API examples](https://docs.anthropic.com/en/api/messages-examples) (a response contains `content`, `stop_reason` such as `"end_turn"` or `"max_tokens"`, and `"usage": { "input_tokens": …, "output_tokens": … }`; requests send `model`, `max_tokens` and `messages` with roles)
- [Anthropic: Pricing](https://docs.anthropic.com/en/docs/about-claude/pricing) (the rate table lists separate input and output prices for each model)
