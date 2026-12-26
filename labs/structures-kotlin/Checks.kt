private var checks = 0

private fun expect(label: String, expected: Any?, actual: Any?) {
    check(expected == actual) { "$label — expected $expected, got $actual" }
    checks++
}

private fun hash() {
    val index = PassIndex(4)
    expect("empty index", null, index[1])
    index.put(1, "East")
    index.put(5, "West")
    index.put(1, "North")
    index.put(-3, "South")
    expect("updated pass", "North", index[1])
    expect("colliding pass", "West", index[5])
    expect("negative ID", "South", index[-3])
    expect("missing ID in a full bucket", null, index[9])
}

private fun expiry() {
    val alarms = Expiry()
    alarms.renew(1, 10)
    alarms.renew(1, 30)
    alarms.renew(5, 20)
    alarms.renew(2, 20)
    alarms.renew(2, 20)
    expect("old deadline", emptyList<Int>(), alarms.due(10))
    expect("deadline included, sorted ties, no repeated pass", listOf(2, 5), alarms.due(20))
    expect("same clock again", emptyList<Int>(), alarms.due(20))
    alarms.renew(2, 35)
    expect("drain overdue alarms in order", listOf(1, 2), alarms.due(40))
    expect("all done", emptyList<Int>(), alarms.due(41))
}

private fun routes() {
    val routes: Garage = mapOf(
        "Car" to listOf(Edge("Exit", 12), Edge("Lift", 2)),
        "Lift" to listOf(Edge("Car", 0), Edge("Exit", 3))
    )
    expect("one direct edge", 1, routes.fewestHops("Car", "Exit"))
    expect("detour beats first discovered exit", 5L, routes.fastest("Car", "Exit"))
    expect("cycle without a path", null, routes.fewestHops("Car", "Roof"))
    expect("directed edges", null, routes.fastest("Exit", "Car"))
    expect("already there", 0L, routes.fastest("Car", "Car"))
    expect("no steps", 0, routes.fewestHops("Car", "Car"))
    val longPath = mapOf("A" to listOf(Edge("B", Int.MAX_VALUE)), "B" to listOf(Edge("C", 1)))
    expect("sum exceeds Int", 2147483648L, longPath.fastest("A", "C"))
}

private fun range() {
    val last = Leaf(listOf(40, 50))
    val middle = Leaf(listOf(20, 30), last)
    val first = Leaf(listOf(1, 5), middle)
    val receipts = ReceiptIndex(listOf(20, 40), listOf(first, middle, last))
    expect("one root descent and two links", listOf(5, 20, 30, 40), receipts.range(4, 41))
    expect("include low, exclude high", listOf(20, 30), receipts.range(20, 40))
    expect("tail", listOf(50), receipts.range(41, 90))
    expect("empty interval", emptyList<Int>(), receipts.range(5, 5))
    expect("before first key", listOf(1), receipts.range(-8, 2))
    expect("empty leaf", emptyList<Int>(), ReceiptIndex(emptyList(), listOf(Leaf(emptyList()))).range(0, 3))
}

private fun merge() {
    val old = listOf(Row(1, "East"), Row(2, "West"), Row(4, "East"))
    val fresh = listOf(Row(2, null), Row(3, "Lift"), Row(4, "Roof"))
    val result = compact(fresh, old)
    expect("newer wins, old-only row survives", listOf(Row(1, "East")) + fresh, result)
    expect("deeper run cannot revive pass 2", result, compact(result, listOf(Row(2, "Old"))))
    expect("only old rows", old, compact(emptyList(), old))
    expect("only fresh rows", fresh, compact(fresh, emptyList()))
    expect("both empty", emptyList<Row>(), compact(emptyList(), emptyList()))
}

private fun bloom() {
    val filter = PassFilter()
    expect("empty filter", false, filter.mightContain(0))
    filter.add(1)
    filter.add(4)
    filter.add(4)
    expect("inserted pass", true, filter.mightContain(1))
    expect("replay", true, filter.mightContain(4))
    expect("false positive from row of 1 and column of 4", true, filter.mightContain(0))
    expect("missing row", false, filter.mightContain(8))
    expect("missing column", false, filter.mightContain(2))
    for (id in 0..15) filter.add(id)
    for (id in 0..15) expect("no false negative for $id", true, filter.mightContain(id))
}

private fun sync() {
    val first = Save("West", "phone", 1)
    val both = Favourites().save(first).save(Save("East", "phone", 2))
    val phone = both.forget("West")
    val tablet = both.save(Save("West", "tablet", 1))
    val merged = phone.merge(tablet)
    expect("independent favourite", true, phone.contains("East"))
    expect("old data cannot revive a removal", false, phone.merge(both).contains("West"))
    expect("unseen save survives", true, merged.contains("West"))
    expect("order of delivery", merged, tablet.merge(phone))
    expect("duplicate delivery", merged, merged.merge(merged))
    expect("different grouping", phone.merge(tablet).merge(both), phone.merge(tablet.merge(both)))
    expect("after seeing both tags, removal sticks", false, merged.forget("West").merge(tablet).contains("West"))
}

fun main(args: Array<String>) {
    val cases = linkedMapOf("hash" to ::hash, "expiry" to ::expiry, "routes" to ::routes,
        "range" to ::range, "merge" to ::merge, "bloom" to ::bloom, "sync" to ::sync)
    for (topic in args.toList().ifEmpty { cases.keys.toList() }) {
        val run = requireNotNull(cases[topic]) { "Choose from ${cases.keys}" }
        val before = checks
        run()
        println("PASS $topic (${checks - before})")
    }
    println("$checks checks passed")
}
