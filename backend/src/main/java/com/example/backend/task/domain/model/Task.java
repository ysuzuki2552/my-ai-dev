package com.example.backend.task.domain.model;

public class Task {

	private TaskId id;
	private String title;
	private boolean completed;

	private Task(TaskId id, String title, boolean completed) {
		this.id = id;
		this.title = title;
		this.completed = completed;
	}

	public static Task create(String title) {
		validateTitle(title);
		return new Task(null, title, false);
	}

	public static Task reconstitute(TaskId id, String title, boolean completed) {
		validateTitle(title);
		return new Task(id, title, completed);
	}

	public void rename(String title) {
		validateTitle(title);
		this.title = title;
	}

	public void complete() {
		this.completed = true;
	}

	public void reopen() {
		this.completed = false;
	}

	public TaskId getId() {
		return id;
	}

	public TaskId requireId() {
		if (id == null) {
			throw new IllegalStateException("Task id is not assigned");
		}
		return id;
	}

	public String getTitle() {
		return title;
	}

	public boolean isCompleted() {
		return completed;
	}

	private static void validateTitle(String title) {
		if (title == null || title.isBlank()) {
			throw new IllegalArgumentException("Title must not be blank");
		}
	}
}
