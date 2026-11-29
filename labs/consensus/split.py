#!/usr/bin/env python3
"""Deterministic three-member consensus teaching fixture.

It models only the evidence discussed in system-design puzzle 10: majority
confirmation, election eligibility, a current-period entry and conflict repair.
It is not a Raft implementation.
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass, field


@dataclass(frozen=True)
class Entry:
    position: int
    election: int
    command: str


@dataclass
class Member:
    name: str
    log: list[Entry] = field(default_factory=list)
    committed: int = 0

    def entry_at(self, position: int) -> Entry | None:
        return next((item for item in self.log if item.position == position), None)

    def append_local(self, entry: Entry) -> None:
        """Append the next contiguous position to a leader's local log."""
        if entry.position != len(self.log) + 1:
            raise AssertionError("a local append cannot skip a log position")
        self.log.append(entry)


def required_majority(member_count: int) -> int:
    if member_count < 1:
        raise ValueError("member_count must be positive")
    return member_count // 2 + 1


def may_confirm(member_count: int, matching_copies: int) -> bool:
    return matching_copies >= required_majority(member_count)


def last_identity(member: Member) -> tuple[int, int]:
    if not member.log:
        return (0, 0)
    last = member.log[-1]
    return (last.election, last.position)


def log_is_at_least_as_up_to_date(voter: Member, candidate: Member) -> bool:
    return last_identity(candidate) >= last_identity(voter)


def replicate_entry(leader: Member, follower: Member, position: int) -> bool:
    """Replicate one entry only when the preceding entry matches."""
    incoming = leader.entry_at(position)
    if incoming is None:
        raise AssertionError("leader is missing the requested position")
    if position > 1 and follower.entry_at(position - 1) != leader.entry_at(position - 1):
        return False
    existing = follower.entry_at(position)
    if existing == incoming:
        return True
    if existing is not None:
        if existing.position <= follower.committed:
            raise AssertionError("a committed entry cannot be replaced")
        follower.log = [item for item in follower.log if item.position < position]
    if position != len(follower.log) + 1:
        return False
    follower.log.append(incoming)
    return True


def matching_prefix_copies(leader: Member, members: list[Member], position: int) -> int:
    expected = leader.log[:position]
    return sum(member.log[:position] == expected for member in members)


def free_spaces(member: Member) -> int:
    free = 1
    for entry in member.log:
        if entry.position > member.committed:
            break
        if entry.command.startswith("grant:"):
            if free == 0:
                raise AssertionError("committed history granted one space twice")
            free -= 1
    return free


def run_split(unsafe_minority_ack: bool) -> list[str]:
    a, b, c = Member("A"), Member("B"), Member("C")
    confirmations: list[str] = []

    ada = Entry(1, 7, "grant:ada")
    a.append_local(ada)
    if not replicate_entry(a, b, 1):
        raise AssertionError("B should accept Ada at the first position")
    if not may_confirm(3, matching_prefix_copies(a, [a, b, c], 1)):
        raise AssertionError("two of three should form a majority")
    # A communicates the new commit position to B before the network cut.
    a.committed = b.committed = 1
    confirmations.append("ada")
    lines = ["before_split committed=1 confirmations=ada"]

    ben = Entry(2, 7, "grant:ben")
    a.append_local(ben)
    ben_result = "unavailable"
    if unsafe_minority_ack:
        confirmations.append("ben")
        ben_result = "confirmed_unsafe"
    lines.append(f"isolated_a copies_for_ben=1 required=2 ben={ben_result}")

    if not log_is_at_least_as_up_to_date(c, b):
        raise AssertionError("C should vote for B's newer history")
    current_period = Entry(2, 8, "no-op")
    b.append_local(current_period)
    if replicate_entry(b, c, 2):
        raise AssertionError("C must reject position 2 while position 1 is missing")
    if not replicate_entry(b, c, 1) or not replicate_entry(b, c, 2):
        raise AssertionError("B should bring C through the complete prefix")
    copies = matching_prefix_copies(b, [a, b, c], 2)
    if not may_confirm(3, copies):
        raise AssertionError("B and C should form a majority")
    b.committed = c.committed = 2
    lines.append(f"majority_side leader=B term=8 committed=2 free={free_spaces(b)}")

    if not replicate_entry(b, a, 2):
        raise AssertionError("A should accept B's suffix after the matching prefix")
    a.committed = 2
    history = ",".join(entry.command for entry in a.log)
    lines.append(f"after_heal confirmations={','.join(confirmations)} history={history}")
    return lines


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--unsafe-minority-ack", action="store_true")
    parser.add_argument("--members", type=int)
    parser.add_argument("--matching-copies", type=int)
    args = parser.parse_args()

    if (args.members is None) != (args.matching_copies is None):
        parser.error("--members and --matching-copies must be supplied together")

    if args.members is not None:
        if args.matching_copies < 0 or args.matching_copies > args.members:
            parser.error("matching copies must be between zero and members")
        required = required_majority(args.members)
        result = "yes" if may_confirm(args.members, args.matching_copies) else "no"
        print(
            f"members={args.members} matching_copies={args.matching_copies} "
            f"required={required} can_confirm={result}"
        )
        return

    for line in run_split(args.unsafe_minority_ack):
        print(line)


if __name__ == "__main__":
    main()
