import { API_BASE_URL } from './config'

async function handleResponse(response, defaultMessage) {
	if (!response.ok) {
		let message = defaultMessage
		try {
			const body = await response.json()
			if (body.message) {
				message = body.message
			}
		} catch {
			// ignore non-JSON error body
		}
		throw new Error(`${message} (${response.status})`)
	}
	if (response.status === 204) {
		return null
	}
	return response.json()
}

export async function fetchTasks() {
	const response = await fetch(`${API_BASE_URL}/tasks`)
	return handleResponse(response, 'タスクの取得に失敗しました')
}

export async function createTask(title) {
	const response = await fetch(`${API_BASE_URL}/tasks`, {
		method: 'POST',
		headers: { 'Content-Type': 'application/json' },
		body: JSON.stringify({ title }),
	})
	return handleResponse(response, 'タスクの追加に失敗しました')
}

export async function updateTask(id, body) {
	const response = await fetch(`${API_BASE_URL}/tasks/${id}`, {
		method: 'PATCH',
		headers: { 'Content-Type': 'application/json' },
		body: JSON.stringify(body),
	})
	return handleResponse(response, 'タスクの更新に失敗しました')
}

export async function deleteTask(id) {
	const response = await fetch(`${API_BASE_URL}/tasks/${id}`, {
		method: 'DELETE',
	})
	return handleResponse(response, 'タスクの削除に失敗しました')
}
