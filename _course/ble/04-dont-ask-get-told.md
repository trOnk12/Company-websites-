---
title: Don't ask, get told
short: Notifications
summary: In puzzle 3, the phone read the battery level by asking for it. A live heart rate can't work that way: asking again and again wastes radio time, and the standard doesn't even allow reading it. Here's how the strap tells the phone instead, and the one step everyone forgets.
takeaway: The phone enables local delivery, then asks the strap to turn on notifications. A successful descriptor write callback confirms the subscription. The first measurement is separate evidence that data is flowing.
---

## The problem

In puzzle 3, the phone read the battery level by asking: "read 2A19". Imagine showing a live heart rate the same way: the phone would have to ask at every connection event. That's a request and an answer each time, even when the value didn't change, and each read waits for a meeting to ask and for the answer (puzzle 3), so the value can be old by the time it arrives. Can the strap just tell the phone when the value changes? For the heart rate, that's the only way the standard allows.

## See it

```diagram notify
```

## The building block

Yes: that's a **notification**. The GATT server sends a characteristic's new value by itself when the server queues an update and the link can carry it, without a separate read request. The meetings still happen; what's saved is the request and answer packets, and delivery still depends on the sensor, radio schedule and available capacity.

But the strap doesn't notify everyone by default. A characteristic can carry extra settings called **descriptors**. Descriptors have UUIDs too, and a client can write them. One of them, the **CCCD** (Client Characteristic Configuration Descriptor, UUID 2902), holds a switch per client: bit 0 on means "notify me". The client turns notifications on by writing that descriptor on the device.

On Android, your app gets a `BluetoothGatt` object when it connects: Android's handle for that connection's GATT client. After service discovery you find the characteristic by its UUIDs. Then turning notifications on takes two separate steps: `setCharacteristicNotification()` on the phone, and `writeDescriptor()` to the strap. A short UUID like 2902 is written in full as Bluetooth's standard base number with those four digits in it, which is the long string in the code.

This example assumes Android 13 or later, the required permission to use the connection, a discovered heart-rate characteristic and no other device operation in progress.

```kotlin
fun startSubscription(
    gatt: BluetoothGatt,
    characteristic: BluetoothGattCharacteristic
): Boolean {
    val cccd = characteristic.getDescriptor(
        UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    ) ?: return false
    if (!gatt.setCharacteristicNotification(characteristic, true)) return false
    val started = gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
    if (started == BluetoothStatusCodes.SUCCESS) return true
    gatt.setCharacteristicNotification(characteristic, false)
    return false
}
```

`setCharacteristicNotification()` prepares the phone to hand this characteristic's notifications to your app. It does not write the strap's setting. The next call asks to write that setting. Its immediate result `BluetoothStatusCodes.SUCCESS` means the request was accepted. In the example, `startSubscription()` returns true at this point, with the write still pending.

Android reports the write result through `onDescriptorWrite()`, a function Android calls back into your app. Match the connection, characteristic and descriptor of the pending operation. A matching `BluetoothGatt.GATT_SUCCESS` confirms the write. A matching failure means report subscription failure and undo local delivery before retrying or ending the connection. Clear the pending operation on disconnect, and ignore results from the discarded connection.

Keep the first actual measurement as its own event. Android delivers it to onCharacteristicChanged(). Record the order you observe. The write result tells you the setting was applied. A measurement tells you the strap sent data and your app received it. A strap that remembers its earlier setting may already have notifications enabled when you reconnect.

## Go deeper: Which event proves that the strap is sending?

On a test strap that starts with its notification switch off, record a line for local enable, request acceptance, the matching descriptor result and the first measurement. At each line, write down what the app can now claim. On reconnect, label the new connection separately.

- You see request accepted, followed by a matching write failure. What should the screen say?::The device is connected, but the attempt to subscribe failed. The app can show a retry or disconnect option. It has no evidence of a working measurement stream.

## The analogy

Instead of phoning the newsroom every hour to ask "anything new?", you subscribe. But the subscription has two halves: you tell your own mailbox to accept the paper, and you send the form to the newspaper. If you have no existing subscription, preparing the mailbox alone leaves it empty.

## Check yourself

- The strap's notification switch is off. Your app calls `setCharacteristicNotification(characteristic, true)` and nothing else. The heart rate changes. What arrives?::*Nothing: the CCCD on the strap was never written||Every change, right away, as notifications are now on >> That call only prepares your own phone. The strap starts sending only when its CCCD is written. >> s4||Only the first change, then the strap waits to be asked >> This strap starts with the switch off. It sends nothing until the phone writes the setting. >> s2::Two steps: your phone, and the switch on the strap.
- The write request was accepted. What evidence lets you mark the strap's notification setting as confirmed?::*A successful write result for this descriptor on this connection||The earlier local enable reported success >> That prepares the phone and leaves the strap's setting unchanged. >> the-building-block||A successful result from the previously disconnected strap session >> It belongs to the old connection. Wait for the result on the current one. >> the-building-block::The immediate check tells you the write can start. The matching result tells you it succeeded.
- What's the difference between a characteristic and a descriptor?::*A characteristic holds a value, while a descriptor is a setting attached to it||A descriptor is a second copy of the value, kept as a backup >> It's not the value: it describes or configures the characteristic. >> s2::Value vs a setting about that value.

## Sources

- [Bluetooth Core Specification 5.4, Vol 3, Part G: GATT](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-54/out/en/host/generic-attribute-profile--gatt-.html) (Client Characteristic Configuration: "Bit 0: Notification. The Characteristic Value shall be notified"; the descriptor value is kept per client)
- [Bluetooth SIG assigned numbers: descriptors](https://bitbucket.org/bluetooth-SIG/public/src/main/assigned_numbers/uuids/descriptors.yaml) (`0x2902`: Client Characteristic Configuration)
- [Android Developers: Transfer BLE data](https://developer.android.com/develop/connectivity/bluetooth/ble/transfer-ble-data) (the sample calls `setCharacteristicNotification()` and then writes the descriptor with `ENABLE_NOTIFICATION_VALUE`)
- [Android Developers: BluetoothGatt](https://developer.android.com/reference/android/bluetooth/BluetoothGatt#writeDescriptor(android.bluetooth.BluetoothGattDescriptor,%20byte[])) and [BluetoothGattCallback](https://developer.android.com/reference/android/bluetooth/BluetoothGattCallback#onDescriptorWrite(android.bluetooth.BluetoothGatt,%20android.bluetooth.BluetoothGattDescriptor,%20int)) (the immediate result and the result of the descriptor write are reported separately)
- [Bluetooth SIG: Heart Rate Service 1.0](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/HRS_v1.0/out/en/index-en.html) (characteristic table: "Heart Rate Measurement / M / Notify / None", no Read property)
