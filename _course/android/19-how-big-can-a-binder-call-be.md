---
title: How big can a Binder call be?
short: Binder's size limit
summary: Your photo editor opens a preview. The same small photo works on one tap and fails on another. What changed between the two taps?
takeaway: Incoming Binder calls share space in the receiving process. Even a small message can run out of room. Keep the photo in a file and send a short reference the preview can use.
experiment: binder
---

## The problem

You tap a photo. Your app puts the image bytes in an Intent and calls `startActivity()` to open its own preview screen. Both screens belong to your app. Why should a system limit matter?

Even here, Android asks system_server to start the Activity. The request travels through Binder. As you saw in puzzle 15, the sender packs the values into a Parcel. The photo bytes now have to fit in the receiving process.

First try a 3 MB photo. Then send the same smaller request twice, changing only how much space other calls occupy.

## See it

```diagram buffer
```

## The building block

A **transaction** carries a message through Binder. The kernel makes room for the incoming data in the receiver’s **Binder buffer**. Android documents about 1 MB for the process. Transactions in progress share that space.

A 3 MB photo cannot fit even if the buffer is empty. A smaller request can fit on the first tap and fail later if other calls occupy more space. As those calls finish and release their space, the same request can fit again. One transaction carries the whole Parcel. To send several smaller messages, the app would have to split the data and handle missing pieces.

## Try it

Keep the incoming Parcel at **400 kB**. First, other calls occupy 500 kB. Then they occupy 750 kB. Will the same Parcel fit both times?

Use a simplified buffer of 1,000 kB. Assume one continuous free space and ignore extra costs. These are invented numbers for this exercise. They do not predict the exact limit on a phone.

## Compare your result

On the first tap, 1,000 − 500 leaves 500 kB. The 400 kB Parcel fits with 100 kB to spare.

On the second tap, 1,000 − 750 leaves 250 kB. The Parcel is 150 kB too large. Only the space used by other calls changed.

## What the exception tells you

Android can report `TransactionTooLargeException` when a large transaction fails. A request needs space in the receiving process. A reply needs space back at the caller. The exception alone cannot tell you which trip failed. Before repeating an action such as saving a photo, check whether it already happened.

For the preview, save the photo first. Send just the file name in the Intent. The preview opens the file from your app’s own storage. Android recommends keeping Intent data to a few kilobytes.

What if a different app shows the preview? The name of a private file grants no access. Share a content link and give the other app temporary permission to read it.

## The analogy

Imagine a shared mailbox. A letter that fit yesterday can be too thick today because other letters are still inside. A note saying where to collect the photo takes much less room.

## Check yourself

- A scanner sends a 300 kB Parcel. In a simplified 1,000 kB Binder buffer, other calls already occupy 800 kB. Can the Parcel fit if we ignore overhead?::*No. Only 200 kB is free||Yes. Each call gets its own 1,000 kB >> The receiver has one shared buffer. Subtract the 800 kB that other calls already occupy. >> try-it||Yes. Binder automatically splits the Parcel >> One transaction must fit. Splitting data would require the app to send separate messages. >> s3::There is room for 200 kB. The 300 kB Parcel needs another 100 kB.
- Your app asks another process to save a photo and return a receipt. The caller sees `TransactionTooLargeException`. What can you conclude from that exception alone?::*The save may have happened. Check before retrying||The request never arrived. Repeat the save >> A reply can fail on its way back after the receiving process has saved the photo. Repeating the save could create a second copy. >> what-the-exception-tells-you||The photo was saved. Only the reply failed >> The request could have failed on the way in, before the receiver had a chance to save anything. >> what-the-exception-tells-you::Either trip could have failed. Check for the saved photo before you try again.
- A drawing app sends the name of its private file to a different app. The Intent arrives. Can the other app now open the file?::*No. Share a content link with temporary read permission||Yes. Delivering an Intent grants file access >> Delivery gets the name to the other app. Reading a private file requires a separate permission. >> what-the-exception-tells-you||Yes. Binder copies the file when it sees its name >> Binder carries exactly what the app sent. The name describes the file and contains none of its bytes. >> s4::The name keeps the message small. A content link with a read grant lets the other app open the file.

## Sources

- [Android reference: TransactionTooLargeException](https://developer.android.com/reference/android/os/TransactionTooLargeException) ("The Binder transaction buffer has a limited fixed size, currently 1MB, which is shared by all transactions in progress for the process.")
- [Android guide: Parcelables and bundles](https://developer.android.com/guide/components/activities/parcelables-and-bundles)
- [Android reference: Parcel](https://developer.android.com/reference/android/os/Parcel)
- [Android guide: Sharing files](https://developer.android.com/training/secure-file-sharing)
