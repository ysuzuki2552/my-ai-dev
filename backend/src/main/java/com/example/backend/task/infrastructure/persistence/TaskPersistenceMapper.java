package com.example.backend.task.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.example.backend.task.domain.model.Task;
import com.example.backend.task.domain.model.TaskId;

@Component
public class TaskPersistenceMapper {

	public Task toDomain(TaskJpaEntity entity) {
		return Task.reconstitute(
				new TaskId(entity.getId()),
				entity.getTitle(),
				entity.isCompleted());
	}

	public TaskJpaEntity toEntity(Task task) {
		TaskJpaEntity entity = new TaskJpaEntity();
		if (task.getId() != null) {
			entity.setId(task.getId().value());
		}
		entity.setTitle(task.getTitle());
		entity.setCompleted(task.isCompleted());
		return entity;
	}
}
