---
title: Which exit route uses the fewest ramps?
short: Visit each junction once, in layers
summary: A driver wants to cross as few ramps as possible. Close the ramp from B to E and find the next best route without trying every possible walk.
takeaway: Breadth-first search visits junctions in layers. With equal costs the first discovery gives the fewest edges. Mark each junction when adding it to the queue.
---

## The problem

The earliest alarm came first because a time mattered. In the garage, assume each ramp counts as one move. The driver starts at A and needs exit E. B and C are one ramp away. A route planner that follows C all the way to E might stop before trying B.

The open ramps are A to B, A to C, B to E, C to D and D to E. In the second case the ramp from B to E closes.

Model this as a **graph**, a collection of places and connections. One place is a **vertex**. A one-way ramp is a directed **edge**. A list beside each letter names the places you can reach in one move from there.

## See it

```diagram fewest-turns
```

## The building block

Use a first-in, first-out queue, a line that serves its earliest arrival first. Start with A marked and waiting. Take A out and add B then C. Removing B can add E, but C already has a place ahead of E. This is **breadth-first search**, or BFS. Everyone one move away gets a turn before anyone two moves away.

Keep a distance for every discovered place. When adding a neighbour, give it the current distance plus one and mark it immediately. If two ramps reach the same place, the second arrival sees the mark. A loop back to A cannot fill the queue forever.

```kotlin
fun hops(roads: Map<String, List<String>>, start: String): Map<String, Int> {
    val distance = mutableMapOf(start to 0)
    val line = ArrayDeque<String>()
    line.addLast(start)
    while (line.isNotEmpty()) {
        val here = line.removeFirst()
        for (next in roads[here].orEmpty()) {
            if (next in distance) continue
            distance[next] = distance.getValue(here) + 1
            line.addLast(next)
        }
    }
    return distance
}
```

Why trust the first discovery? A shorter route would have come from an earlier layer, which already had its turn. For the actual directions, save the previous junction when a new one enters the line. Follow those pointers backwards from E, then reverse the result. A missing E after the line empties means unreachable.

With V reachable places and R outgoing ramps from them, the loop takes O(V + R) expected work assuming cheap map operations. It keeps O(V) extra entries. Log each addition if the app repeats a junction. A mark made only when leaving the line lets duplicate arrivals pile up.

## Go deeper: Can two correct searches give different directions?

Open a second two-ramp route by adding C to E. Taking C before B changes who first discovers E. Both walks still cost two. If the app must always display the same directions, agree on a consistent order for reading neighbours.

- Does changing that order ever make the minimum count three?::No. It changes ties within a layer without changing the layer numbers.

## The analogy

Drivers wait in one line. Each driver may invite friends, but the friends join at the back. Nobody they invite can jump ahead of the people already waiting.

## Check yourself

- Add a direct one-way ramp from A to E. What does the driver need?::*One ramp||Two ramps via B >> The direct connection is discovered from the start. >> the-building-block||Zero ramps because E is visible >> Seeing E as a neighbour still requires crossing one ramp. >> s3::The new edge places E in the first layer.
- Why mark a junction when it enters the line?::To keep its outgoing ramps sorted >> The order of neighbours can vary. >> the-building-block||*To prevent a second pending copy||To make every ramp take one minute >> The queue cannot change travel times. >> s3::The first arrival already fixes the minimum number of ramps.
- Two routes use two and three ramps. Each ramp takes four minutes. Which wins on time?::Three ramps, twelve minutes >> Every extra ramp adds the same positive cost. >> the-building-block||Either route, since both reach E >> Reaching the same place does not imply the same time. >> s3||*Two ramps, eight minutes::With equal positive costs the fewest edges also cost the least.

## Sources

- [NetworkX, shortest paths](https://networkx.org/documentation/stable/reference/algorithms/shortest_paths.html) — “shortest path in hops”
