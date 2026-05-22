package com.example.backend.task.domain.repository;

import java.util.List;
import java.util.Optional;

import com.example.backend.task.domain.model.Task;
import com.example.backend.task.domain.model.TaskId;

public interface TaskRepository {

	List<Task> findAll();

	Optional<Task> findById(TaskId id);

	Task save(Task task);

	void delete(TaskId id);
}
