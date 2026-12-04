# Website audiences and proposed service

**4 December 2026.** The site serves four different visitor tasks. Keep the homepage as Mateusz’s professional identity and give each audience a destination it can share directly. Use the same [component catalogue](DESIGN-SYSTEM.md) across the routes.

## Independent AI walkthroughs

Two reviewers inspected the site independently, each taking two roles. Their observations concern the source, information hierarchy and visible claims. First-click predictions are hypotheses. They did not interview visitors or observe buying behavior.

| Visitor and task | What the existing site offers | Gap and proposed destination |
| --- | --- | --- |
| Recruiter on a phone. Confirm Android/KMP experience and reach Mateusz. | The homepage gives the role, availability and email. Menu → Portfolio reveals shipped work and links to the Wire PR search. | Keep the homepage as a CV and make a short Android/KMP work section easy to reach. Use one concrete example with Mateusz’s role, the change and a directly checkable reference. |
| Owner of a small business without IT. Reduce time spent sorting and replying to requests. | “How I use AI” explains engineering practices. The reservation lab illustrates how a technical process handles a race. | The Polish [automation page](automatyzacja/) demonstrates answers drawn from a fictional salon’s documents. The homepage and shared menu both link to it. |
| Parent near Wschowa. Find math help for a class-eight student, the rate and how to ask about a time. | The separate Polish tutoring page already has the class-specific rate, formats, introductory meeting and contact. Review found no homepage path before the menu pilot. | The homepage footer names the subject and links to the tutoring page. Use its direct URL for parent-facing links. Test whether parents find the new footer entry from the homepage. |
| Developer learning system design. Find a runnable exercise. | The course catalogue has separate distributed and mobile System Design routes. Reservations cover competing backend requests. The mobile course links to a two-phone offline sync lab. | Keep Courses visible. Use those examples when testing whether visitors can distinguish the two learning paths and open a runnable exercise. |

## First service hypothesis

The initial offer starts with one enquiry or booking process. The [service demo](automatyzacja/#demo) runs locally and shows a cited answer, a rephrased question and a handoff when the source has no answer. It uses three embedded documents for a fictional salon. Price each pilot by scope and state implementation, tools and support separately. A planning example of 12–16 hours at PLN 165/hour is PLN 1,980–2,640 before tool charges. That is an effort estimate for a small pilot with prepared sources and a handover, subject to discovery and testing.

A generative version could retrieve approved text on a server, pass its excerpts to the model and cite the source in the result. It needs a server-side key, a usage limit, and test questions that should trigger a handoff. At an illustrative 2,000 input and 300 output tokens per answer, 1,000 GPT-5.4 mini answers cost about USD 2.85 in model tokens. Hosting, retrieval, tool calls and maintenance are separate. See the [model rates](https://developers.openai.com/api/docs/models/gpt-5.4-mini) and [retrieval documentation](https://developers.openai.com/api/docs/guides/retrieval).

For a small business with a shared inbox, offer a pilot for one kind of enquiry. A new enquiry gets classified and a reply is drafted. A staff member approves or corrects the draft before sending it. Unclear enquiries and failures go back to the existing inbox. The owner can pause the automation and continue using the inbox manually.

Show one ordinary enquiry and one ambiguous enquiry in a synthetic demo. Define the handover in advance. Include who owns the accounts and data, what staff can change, how to pause the workflow and what support the pilot includes. Discuss price and scope after identifying the workflow. Measure minutes per enquiry and corrections against the client’s baseline if a real pilot runs. The reservation demo can illustrate software design quality. The service page needs its own demonstration of the proposed enquiry workflow.

The [OECD D4SME survey](https://www.oecd.org/en/publications/empowering-smes-in-the-age-of-ai_bf5a9816-en.html) reports time for training, maintenance costs and skills gaps among surveyed businesses. Its sample was non-representative. Use it as background for questions about adoption and handover. Local demand, willingness to pay and impact are open questions.

## Validation before expanding the homepage

Use the same tasks on the current homepage and a prototype with clear route labels. Start participants on a phone. Ask what they would click and let them continue without hints. Record the first click, completion, wrong turns and where the wording was unclear. Test tasks with people who actually fit the roles. Use synthetic data for prototypes and stop at the contact step. This follows the distinction between assumptions, research questions and actual user needs in the [GOV.UK Service Manual](https://www.gov.uk/service-manual/user-research/plan-user-research-for-your-service).

For demand, ask a few owners to describe the last week of enquiries. Learn which steps repeat, how exceptions are handled and who could own the process after handover. Test one narrow offer based on those observations. Strong evidence is a buyer willing to scope a paid pilot. Attractive copy, simulated preference and time saved in a toy demo are earlier signals.
