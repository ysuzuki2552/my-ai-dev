package com.example.backend.task.domain.model;

import java.util.Objects;

public record TaskId(Long value) {

	public TaskId {
		Objects.requireNonNull(value, "id must not be null");
	}
}
