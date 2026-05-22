package com.example.backend.task.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.example.backend.task.domain.model.Task;
import com.example.backend.task.domain.model.TaskId;
import com.example.backend.task.domain.repository.TaskRepository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class TaskRepositoryImpl implements TaskRepository {

	private final TaskSpringDataRepository springDataRepository;
	private final TaskPersistenceMapper mapper;

	@Override
	public List<Task> findAll() {
		return springDataRepository.findAll().stream()
				.map(mapper::toDomain)
				.toList();
	}

	@Override
	public Optional<Task> findById(TaskId id) {
		return springDataRepository.findById(id.value())
				.map(mapper::toDomain);
	}

	@Override
	public Task save(Task task) {
		TaskJpaEntity saved = springDataRepository.save(mapper.toEntity(task));
		return mapper.toDomain(saved);
	}

	@Override
	public void delete(TaskId id) {
		springDataRepository.deleteById(id.value());
	}
}
