#!/bin/bash
# queue.sh: grade every run in queue.txt one at a time (lines are added as runs finish)
M=$(cd "$(dirname "$0")" && pwd)
while true; do
  r=$(head -1 $M/queue.txt 2>/dev/null); [ -z "$r" ] && { sleep 20; continue; }
  sed -i 1d $M/queue.txt; $M/grade.sh $r > $M/results/$r.log 2>&1
done
