package com.example.backend.task.application.command;

import java.util.Optional;

public record UpdateTaskCommand(Optional<String> title, Optional<Boolean> completed) {

	public boolean hasUpdates() {
		return title.isPresent() || completed.isPresent();
	}
}
