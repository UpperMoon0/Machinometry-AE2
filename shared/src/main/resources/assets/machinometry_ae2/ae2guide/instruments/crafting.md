---
navigation:
  parent: machinometry_ae2:instruments/first-reading.md
  title: Crafting jobs
  icon: machinometry_ae2:cpu_usage
  position: 50
item_ids:
- machinometry_ae2:cpu_usage
- machinometry_ae2:crafting_memory
- machinometry_ae2:active_jobs
- machinometry_ae2:crafting_progress
- machinometry_ae2:completion
- machinometry_ae2:backlog
- machinometry_ae2:cpu_alarm
---

# Follow a crafting job

Open **Readings** on the **ME Crafting Progress Gauge** to select **ME Crafting Backlog Gauge**.

Open **Readings** on the **ME Crafting CPU Gauge** to select **ME Crafting Job Counter**.

<ItemImage id="machinometry_ae2:cpu_usage" scale="2" />

Teach the grid to craft oak planks. Supply 16 oak logs and request 64 planks in a terminal. Mount the dials on exposed connections of that grid. Fast jobs can finish before a dial samples them.

## Is there a free CPU?

The **Crafting CPU Gauge** shows busy CPUs over the total reported by AE2. The **Crafting Job Counter** counts active jobs. The **Crafting Storage Meter** adds the installed bytes reported by those CPUs. A single job still needs to fit on one CPU.

## Is the job advancing?

Compare **Crafting Progress** with **Crafting Backlog**. The first shows completed work against total tracked work. The second shows remaining work across active jobs. AE2 tracks intermediate ingredients too. Starting another job can lower the percentage.

The **Crafting Completion Meter** counts successful jobs in the last 20 complete ticks. One request for 64 planks counts as one finished job. Cancelled jobs do not count. Progress goes blank with no active jobs.

## Why did the warning light up?

The **Crafting CPU Warning** counts idle CPUs that could not return items to storage. Check free cell space and filters. On 1.21.1 it also counts explicitly suspended jobs. Resume a suspended job in AE2. Slow processing by itself never raises this alarm.

<Recipe id="machinometry_ae2:cpu_alarm" />

[Check available patterns](selection.md)
