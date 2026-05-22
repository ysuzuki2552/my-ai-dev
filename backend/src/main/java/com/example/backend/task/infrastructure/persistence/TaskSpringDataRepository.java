package com.example.backend.task.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskSpringDataRepository extends JpaRepository<TaskJpaEntity, Long> {
}
