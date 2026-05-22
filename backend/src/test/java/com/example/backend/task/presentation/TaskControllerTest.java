package com.example.backend.task.presentation;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void listTasks_returnsOkWithEmptyArray() throws Exception {
		mockMvc.perform(get("/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void createTask_returnsCreated() throws Exception {
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content("{\"title\":\"買い物\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("買い物"))
				.andExpect(jsonPath("$.completed").value(false));
	}

	@Test
	void createTask_withBlankTitle_returnsBadRequest() throws Exception {
		mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content("{\"title\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").exists());
	}

	@Test
	void updateTask_updatesCompleted() throws Exception {
		String created = mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content("{\"title\":\"勉強\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();

		long id = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

		mockMvc.perform(patch("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content("{\"completed\":true}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.completed").value(true));
	}

	@Test
	void updateTask_withEmptyBody_returnsBadRequest() throws Exception {
		String created = mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content("{\"title\":\"買い物\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();

		long id = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

		mockMvc.perform(patch("/tasks/{id}", id)
						.contentType(APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("At least one field must be provided for update"));
	}

	@Test
	void updateTask_notFound_returnsNotFound() throws Exception {
		mockMvc.perform(patch("/tasks/999")
						.contentType(APPLICATION_JSON)
						.content("{\"completed\":true}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Task not found: 999"));
	}

	@Test
	void deleteTask_returnsNoContent() throws Exception {
		String created = mockMvc.perform(post("/tasks")
						.contentType(APPLICATION_JSON)
						.content("{\"title\":\"削除対象\"}"))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();

		long id = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

		mockMvc.perform(delete("/tasks/{id}", id))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/tasks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void deleteTask_notFound_returnsNotFound() throws Exception {
		mockMvc.perform(delete("/tasks/999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Task not found: 999"));
	}
}
