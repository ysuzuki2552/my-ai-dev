package com.example.backend.task.presentation;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.example.backend.task.application.command.CreateTaskCommand;
import com.example.backend.task.application.command.UpdateTaskCommand;
import com.example.backend.task.domain.model.Task;
import com.example.backend.task.presentation.dto.CreateTaskRequest;
import com.example.backend.task.presentation.dto.TaskResponse;
import com.example.backend.task.presentation.dto.UpdateTaskRequest;

@Component
public class TaskPresentationMapper {

	public CreateTaskCommand toCommand(CreateTaskRequest request) {
		return new CreateTaskCommand(request.title());
	}

	public UpdateTaskCommand toCommand(UpdateTaskRequest request) {
		return new UpdateTaskCommand(
				Optional.ofNullable(request.title()),
				Optional.ofNullable(request.completed()));
	}

	public TaskResponse toResponse(Task task) {
		return new TaskResponse(
				task.requireId().value(),
				task.getTitle(),
				task.isCompleted());
	}
}
