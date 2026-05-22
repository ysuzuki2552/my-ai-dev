package com.example.backend.task.presentation;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.task.application.TaskApplicationService;
import com.example.backend.task.presentation.dto.CreateTaskRequest;
import com.example.backend.task.presentation.dto.TaskResponse;
import com.example.backend.task.presentation.dto.UpdateTaskRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {

	private final TaskApplicationService taskApplicationService;
	private final TaskPresentationMapper presentationMapper;

	@GetMapping
	public List<TaskResponse> listTasks() {
		return taskApplicationService.listTasks().stream()
				.map(presentationMapper::toResponse)
				.toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TaskResponse createTask(@Valid @RequestBody CreateTaskRequest request) {
		return presentationMapper.toResponse(
				taskApplicationService.createTask(presentationMapper.toCommand(request)));
	}

	@PatchMapping("/{id}")
	public TaskResponse updateTask(
			@PathVariable Long id,
			@RequestBody UpdateTaskRequest request) {
		return presentationMapper.toResponse(
				taskApplicationService.updateTask(id, presentationMapper.toCommand(request)));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteTask(@PathVariable Long id) {
		taskApplicationService.deleteTask(id);
	}
}
