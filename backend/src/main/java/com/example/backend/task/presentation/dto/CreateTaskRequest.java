package com.example.backend.task.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateTaskRequest(@NotBlank(message = "Title must not be blank") String title) {
}
