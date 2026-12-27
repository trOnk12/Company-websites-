---
title: Why is Ada’s new bookmark missing?
short: Why is Ada’s new bookmark missing?
summary: Find out why the same refresh shows one bookmark at nine seconds and two at ten.
takeaway: A cache entry needs a suitable key and a freshness policy.
---

## The problem

Ada has one bookmark, “river”. She saves “hill” and refreshes the list. The database holds both names, yet her screen still shows only “river”.

The app stores a copy of the list in a **cache**, an area of memory where it keeps answers for reuse. That way, it can skip a database query on Ada’s next visit. Saving a bookmark changes the database. What changes the copy?

## See it

```diagram cache
```

## The building block

Ada and Ben both use the same route to fetch bookmarks. The route alone can’t tell the app whose list to return. The app gets Ada’s identity from her signed-in session and uses it as the key to find her copy. It reuses the copy only if it exists and the clock is still before its expiry time.

- At 0 seconds, Ada has no copy yet. The app reads “river” from the database and saves a copy for ten seconds.
- At 1 second, the database commits “hill”. The app leaves the copy alone. It now holds a stale answer, an older version of the right list.
- At 9 seconds, the app finds Ada’s copy. Nine is less than ten, so the app skips the query and returns only “river”.
- At 10 seconds, the clock has reached the deadline. The app reads the database again and gets “hill” and “river”.

The clock starts when the app makes the copy. Reading it again at 9 leaves the deadline at 10. In this example Ada can get an old answer for nine seconds after the save.

### What if Ada needs to see the change immediately?

Delete Ada’s copy as soon as the write commits. This is called invalidation. Repeat the read at 9. The time is the same, but the copy is gone, so the app has to read both names. If several servers keep private copies, each needs to learn about the change.

If Ben opens his list at 9, the app looks under Ben’s key. It finds no copy and reads Ben’s rows. He has no bookmarks, so an empty list is correct.

## Try it

[Run the browser experiment](https://pachulski.dev/labs/backend-workbench/#11-cache)

Compare Ada at 9 with the same read after invalidation. Which line tells you whether the app checked the database?

### Can a brand-new copy still be wrong?

Ada’s list was correct when the app copied it. A copy for a different request can be wrong from the start. If Ada filters her list, include the filter in the key. If she changes pages, include the page too.

[Play Still Green · Orders](https://pachulski.dev/labs/still-green/#orders) and ask about two orders on the same account. Suppose the copy expires after one second. If both questions arrive within that second, which number does the key still need?

### Optional local lab

Run the Python exercise in the Core workbench. Just after the line that inserts “hill”, add this line to remove Ada’s copy. Her owner number is 1.

```python
cache.pop(1)
```

Predict which assertion fails, then update the expected list at 9 and run the exercise again.

[Open the local exercise files](https://github.com/trOnk12/Company-websites-/tree/main/labs/bookmark-service#core-workbench)

## Check yourself

- Which key keeps Ada’s bookmarks separate from Ben’s?::*The verified owner and list options||The route and list options alone >> Both people can open the same route with the same options. >> the-building-block::The owner tells the app whose list to look up.
- Ada changes a filter two seconds after loading her list. Can the app safely reuse a copy labelled only with her name?::Yes, the copy has eight seconds left >> The new filter can select different rows while the old copy is still within its lifetime. >> try-it||*No, the key must distinguish the filters::A time check cannot tell which filter produced the list.
- Suppose Ada first loads the list at 4 seconds and saves hill at 5. The app keeps the copy for ten seconds without invalidation. When does a read first have to reload?::*At 14 seconds||At 15 seconds >> The clock starts when the app copies the list at 4. Saving hill does not restart that clock. >> the-building-block::The copy expires at 4 + 10 = 14. A read at 14 fails the strict time check.

## Sources

- [Technical reference](https://www.rfc-editor.org/rfc/rfc9111.html)
