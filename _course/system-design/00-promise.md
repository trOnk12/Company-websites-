---
title: Two drivers tap Reserve. Who gets the last space?
short: Who gets the last space?
summary: Separate what the map shows from what the app promises when it confirms.
takeaway: Two phones can show the same free space. At most one driver can have it booked for the same time.
---

## The problem

The lot has one space left for tonight, B12. At 19:00, Ada and Ben each open the app and see “1 space free.” Ada taps Reserve. Before Ben’s map updates, he taps Reserve too. Imagine both phones now say “B12 is yours.” What will happen when both drivers arrive?

A **reservation** is the service’s saved record that assigns a space to a driver for a particular time. Once Ada’s reservation is saved and the app confirms it, Ben can still be looking at the old map. His tap must get a refusal if Ada still holds the space.

## See it

```diagram promise
```

## The building block

Keep track of three things. The map tells you what was free when it last checked. A request is the message the phone sends when you tap Reserve. The saved booking tells you who actually has the space.

An **invariant** is a rule that must hold after each completed change. For B12 tonight, write it in one sentence: “B12 can have zero or one current booking.” Count a booking once the service has finished saving it. In this exercise every saved booking is for tonight and none has been cancelled.

Picture a ticket booth. Two people can see “1 ticket left” on a sign. The clerk checks who holds the seat before handing out a ticket. Once the clerk issues the last ticket, the sign can take a moment to catch up.

A timeout means the phone stopped waiting for a reply. If the service saved Ada’s booking just before the connection dropped, Ada still holds B12. We’ll reproduce that kind of lost reply in puzzle 2.

## Read the two bookings

The table shows a deliberately broken run. Start by reading one row. Ada, B12 means “Ada has B12 booked tonight.”

| Driver | Space |
| --- | --- |
| Ada | B12 |
| Ben | B12 |

Which row would you need to change so that Ada keeps B12 and Ben parks elsewhere? Think through that before opening the code. The reading exercise below checks saved records. The race lab under Try it runs two booking attempts in your browser.

## Go deeper: Read the booking table with SQL

**SQL** is a language for reading and changing records in a database. A question we send to the database is called a query. Our first question is “Which drivers have B12 booked tonight?” Use the two rows you just read.

```sql
SELECT driver
FROM bookings
WHERE space = 'B12';
```

Read the middle line first, then the last line, then the first line. This is a way to work out the answer by hand.

| Line | What to do by hand |
| --- | --- |
| **FROM** bookings | Start with the table named bookings. Each row gives one driver and their space. |
| **WHERE** space equals B12 | Look down the Space column. Keep each row where the value is B12. |
| **SELECT** driver | From each kept row, copy just the Driver value into the answer. |

Try this on Ben’s row. His space is B12, so keep the row and copy Ben. Then try Ada’s row. Predict the complete list and how many rows it has before you run the code.

The first three lines of the runnable block build the same practice table. The first names its two columns and says their values are text. The next two add Ada and Ben. Single quotes mark text values such as 'Ada' and 'B12'. The browser starts with a fresh table every time you click “Run SQL.”

```sql run
CREATE TABLE bookings (driver TEXT, space TEXT);
INSERT INTO bookings VALUES ('Ada', 'B12');
INSERT INTO bookings VALUES ('Ben', 'B12');

SELECT driver
FROM bookings
WHERE space = 'B12';
```

Click “Run SQL” and compare the result table with your prediction. Look for both names regardless of their order. Two saved bookings for B12 tonight break the rule.

Now ask the wrong question. Click “Edit SQL” and replace just the last line with this line. Predict which rows will pass the check, then click “Run SQL” again.

```sql
WHERE driver = 'B12';
```

The result has zero rows. The new check searches for a driver named B12. The two bookings are still in the setup. An empty answer can mean you asked the wrong question. Click “Restore original SQL” and run it again to see both names.

Finally, change the data. If the editor is closed, click “Edit SQL” again. Imagine an example where a second space is available. Replace only the line that adds Ben’s booking with this one.

```sql
INSERT INTO bookings VALUES ('Ben', 'B13');
```

Leave the last line alone. Predict who will appear in the answer, then run it. Ada is now the only driver it finds for B12. This time the answer changes because the data changed.

- Compare your two edits. Which edit changed the starting rows and which changed only the question?::Editing Ben’s starting booking changed the rows. Changing the column in the last line changed only the question.

## Try it

Open the race and set Available spaces to 1. Run it with Ada first and record who gets the space. Change First request to Ben. Before running again, predict who will get the space and how many bookings will exist. Then set Available spaces to 2. This version counts two interchangeable spaces. Predict how many drivers receive a booking and check the result.

[Run the two-phone race](https://pachulski.dev/labs/parking-design/#race)

## Check yourself

- Ben’s map still shows B12 free after Ada gets it. Which observation proves a double booking?::Ada and Ben both asked for B12 tonight >> A request can be refused. Find the saved bookings. >> the-building-block||*Ada and Ben both hold B12 tonight::Both drivers hold the same space for the same time.
- Ada books B12 tonight. Ben books B12 tomorrow. Do these bookings break tonight’s rule?::*No, they cover different times||Yes, B12 appears twice >> Check the time as well as the space. >> the-building-block::Tonight’s rule covers bookings that overlap tonight.
- Ada’s phone stops waiting a moment after she taps Reserve. Which conclusion can she draw?::*Her booking may have been saved||The service must have refused her >> The missing reply leaves the result unknown to the phone. >> the-building-block::The phone needs another way to find out what the service saved.

## Sources

- [SQLite · SELECT](https://www.sqlite.org/lang_select.html) — “Only rows for which the WHERE clause expression evaluates to true are included”
