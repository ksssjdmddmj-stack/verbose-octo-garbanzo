package com.voidabilities.ability;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny server-tick scheduler for "undo this in N ticks" jobs. */
public final class Scheduler {
	private record Task(int[] remaining, Runnable action) {}

	private static final List<Task> TASKS = new ArrayList<>();
	private static final List<Task> PENDING = new ArrayList<>();

	private Scheduler() {}

	public static void runLater(int ticks, Runnable action) {
		PENDING.add(new Task(new int[] {ticks}, action));
	}

	public static void tick() {
		TASKS.addAll(PENDING);
		PENDING.clear();
		Iterator<Task> it = TASKS.iterator();
		List<Runnable> due = new ArrayList<>();
		while (it.hasNext()) {
			Task task = it.next();
			if (--task.remaining()[0] <= 0) {
				due.add(task.action());
				it.remove();
			}
		}
		due.forEach(Runnable::run);
	}
}
