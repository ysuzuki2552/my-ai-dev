package com.example.backend.task.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.shared.exception.BusinessRuleException;
import com.example.backend.shared.exception.NotFoundException;
import com.example.backend.task.application.command.CreateTaskCommand;
import com.example.backend.task.application.command.UpdateTaskCommand;
import com.example.backend.task.domain.model.Task;
import com.example.backend.task.domain.model.TaskId;
import com.example.backend.task.domain.repository.TaskRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskApplicationService {

	private final TaskRepository taskRepository;

	@Transactional(readOnly = true)
	public java.util.List<Task> listTasks() {
		return taskRepository.findAll();
	}

	@Transactional
	public Task createTask(CreateTaskCommand command) {
		try {
			Task task = Task.create(command.title());
			return taskRepository.save(task);
		} catch (IllegalArgumentException ex) {
			throw new BusinessRuleException(ex.getMessage());
		}
	}

	@Transactional
	public Task updateTask(Long id, UpdateTaskCommand command) {
		if (!command.hasUpdates()) {
			throw new BusinessRuleException("At least one field must be provided for update");
		}
		Task task = findTaskOrThrow(id);
		applyUpdate(task, command);
		return taskRepository.save(task);
	}

	@Transactional
	public void deleteTask(Long id) {
		findTaskOrThrow(id);
		taskRepository.delete(new TaskId(id));
	}

	private Task findTaskOrThrow(Long id) {
		return taskRepository.findById(new TaskId(id))
				.orElseThrow(() -> new NotFoundException("Task not found: " + id));
	}

	private void applyUpdate(Task task, UpdateTaskCommand command) {
		try {
			command.title().ifPresent(task::rename);
			command.completed().ifPresent(completed -> {
				if (completed) {
					task.complete();
				} else {
					task.reopen();
				}
			});
		} catch (IllegalArgumentException ex) {
			throw new BusinessRuleException(ex.getMessage());
		}
	}
}
