# My MCP tool made a fixed button look broken

I changed one line of Kotlin to give a Compose search button its missing label. The Compose test passed after the edit. The screenshot looked exactly the same.

I asked my MCP tool for the button from each preview. Both times it returned this object.

```json
{
  "button": {
    "role": "Button",
    "actions": "OnClick",
    "mergingSemantics": "true"
  }
}
```

Where had the label gone between the preview and the reply?

## The line we threw away

In the repaired preview, the button handles the click and its child icon supplies the name. The server found both nodes. In button-only mode, this branch in `server.py` discarded the child’s semantics.

```python
result = {"button": own}
if not direct:
    result["descendants"] = descendants
return result
```

Including the child made the Kotlin edit visible in the reply.

```diff
- "descendants": []
+ "descendants": [{"role":"Image","contentDescription":"Search"}]
```

In this format, an empty list means the server looked under the button and found no child semantics in the export. If the field is missing, the client can’t tell whether the server looked.

## Follow one reply to the client

A Model Context Protocol (MCP) tool can return an object in `structuredContent`. It can also send blocks in `content`, including images and text. A host decides what to pass to the model. Imagine a host that builds its prompt like this.

```python
text = [b.text for b in reply.content if b.type == "text"]
```

I deliberately made the server return the compact object with an empty list of blocks. The SDK client received all six objects. The line above produced six empty lists. Nothing in that loop raised an error. A [closed Kimi Code issue](https://github.com/MoonshotAI/kimi-code/issues/2554) describes a similar loss at the adapter boundary. This example uses our own adapter.

The [MCP tools specification](https://modelcontextprotocol.io/specification/2026-07-28/server/tools) recommends including a JSON text copy for older clients. On Python SDK 2.4.0, returning the compact data as a typed `dict[str, object]` produced both representations automatically in this test. Building a raw `CallToolResult` gave me control over which ones to include.

## What did a smaller reply cost?

I used three real Android CLI previews before and after the edit. The Android project has one button per preview. One gets its name from an icon, one loses that name until the repair, and one puts the name on the parent. I checked the evidence against the six recorded Compose test outcomes.

| Format, six replies | Bytes | Structured reader | Text-only reader |
| --- | ---: | ---: | ---: |
| PNG only | 47,076 | No input | No input |
| Full trees and JSON text copies | 27,716 | 6/6 | 6/6 |
| Button alone and text copies | 2,438 | 3/6 | 3/6 |
| Button plus child semantics, structured only | 1,932 | 6/6 | No input |
| Button plus child semantics and text copies | 2,954 | 6/6 | 6/6 |

Each score counts name checks that agreed with Compose. “No input” means the channel contained no data for that reader to score. The PNG replies carried images, which neither reader interprets.

Using only the button’s own properties falsely flagged three of the five correctly named samples. It missed the name on the first icon twice and on the repaired icon once. Keeping the child evidence cost **516 bytes across all six replies** with text copies enabled. The compact format was still 89.3% smaller than the full trees with the same fallback.

The totals count JSON-RPC response bytes, including newlines. Token billing was outside the experiment. The client recovered all six PNGs byte for byte. All six source images were identical.

## Reject a broken reply. Keep the broken button.

The [18 December SDK release](https://github.com/modelcontextprotocol/python-sdk/releases/tag/v2.4.0) added provisional client middleware. I used it to check the compact result before either reader saw it. The middleware checks that the reply completed, then calls these two helpers from `guard.py`.

```python
data = raw.get("structuredContent")
require_shape(data)
require_text_mirror(raw, data)
```

For these fixtures, the first helper requires a button with the expected role, click action and merge flag, and a list containing at most one image. A description on either node must be a string. The second helper requires one text block whose decoded JSON matches the object. Asking for a text mirror is a local choice for these two readers.

I replayed eight calls using the broken button and its repair. The guard rejected six replies that omitted the child list, omitted the text copy or supplied a conflicting copy. It accepted both complete replies. The first accurately described an unnamed button. The second included the new “Search” label.

Five more calls went to a separate test server. It removed the button, changed its click action, substituted a string for the child object, or supplied a numeric description on the button or child. Every faulty object came with an accurate text copy. All five failed the shape check. These thirteen guard calls are separate from the byte measurements.

## Repeat the experiment

Extract the lab into a fresh directory on Linux with Python 3.12. Run the commands there. The replay writes new responses over the extracted recordings.

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
.venv/bin/python run.py
.venv/bin/python guard.py
sha256sum -c check-1
```

The script starts a real MCP server subprocess and a client using Python SDK 2.4.0, protocol revision 2026-07-28. A relay records the responses. Each measurement run makes 42 tool calls across seven formats. The byte totals exclude discovery, tool listing and requests. The two extra formats exercise the SDK’s automatic dictionary serialization and a deliberately conflicting text mirror. The three archived run summaries agree. The checksum manifest covers one full set of replies and the results file recorded with Python 3.12.16. Other Python patch versions can change the version string in the results file.

This is a test of the information delivered to two client adapters. No language model ran in this experiment. The check looks for an exact “Search” description in a controlled single-action example. A general checker would have to handle nested actions, text and cleared semantics. [Compose tests use the merged tree by default](https://developer.android.com/develop/ui/compose/accessibility/semantics). TalkBack can group information differently.

Here’s the regression test I’d keep. Give the tool a known broken input and its repair. Check that the consumer can still tell them apart after every change to the response format.
