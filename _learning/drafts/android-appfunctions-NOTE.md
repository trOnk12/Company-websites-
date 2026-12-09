# Note for the AppFunctions draft

Draft: `_learning/drafts/android-appfunctions.md`. To publish it, move it to `_learning/` and run
`npm run build:learning && npm run og:learning && npm test`. I test-built it as a card and it passed
the build's format checks.

## What I couldn't verify

- **A real call.** I compiled the example and read the generated code, but didn't install it on an
  Android 16 phone or call it from an assistant. The call path comes from the platform source, not
  from watching a call.
- **The `.v2` manifest property.** Jetpack 1.0.0 uses `android.app.appfunctions.v2`; the public
  AppSearch indexer reads `android.app.appfunctions`. My guess is that a newer AppSearch module
  isn't public yet. The draft labels it as a guess.
- **Which assistants and devices can call AppFunctions today.** Google names Gemini (private
  preview / Connected Apps Platform) and the Galaxy S26. I found no official list of other assistants
  or device makers.
- **The `EXECUTE_APP_FUNCTIONS_TRUSTED` role (`SYSTEM_UI_INTELLIGENCE`):** which package holds it
  on a given phone.
- **The UI automation framework.** The only official description is the February post. I found no
  developer docs, and nothing official on how it reads screens. Some articles say it uses
  accessibility APIs; I left that out.
- **The coroutines dependency.** I had to add `kotlinx-coroutines-android` myself. I can't tell
  whether that's intended or a gap in the library's published dependencies.
- **Docs vs. library status.** The docs still say "experimental preview" while the library is stable
  1.0.0. The draft reports both.

## Format note

Your learning cards are about 400 words; this is about 2,300, because the brief asked for a layered
deep dive. It uses the card front matter and required sections, so it builds as a card. If you want
it card-sized, the Layer 1–3 sections and the hands-on example would be the core to keep. The site's
Markdown has no tables or Mermaid, so the call flow is an ASCII diagram in a code block.

## Title options

1. An AppFunction is a bound service that an assistant finds through a search index *(current)*
2. How Gemini calls a function inside your Android app: AppFunctions, one layer at a time
3. AppFunctions from the inside: XML at build time, AppSearch at install time, Binder at call time

## LinkedIn teaser

When Gemini answers "show me pictures of my cat from Samsung Gallery", it doesn't tap through the
gallery. It calls a Kotlin function inside the app. I wanted to know how, so I read the Android source
and built a small dog-walk app against AppFunctions 1.0.0. There are three layers. At build time, a KSP
processor turns your KDoc into an XML description of your functions. At install time, AppSearch indexes
that XML. At call time, system_server checks the caller's permission and binds to a service that only it
may call. That also answers who can call your functions: not any app from the Play Store, only the
system assistant. Full walkthrough, with the generated code and what I couldn't verify: [link]
