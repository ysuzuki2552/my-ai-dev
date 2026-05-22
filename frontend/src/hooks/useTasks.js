import { useCallback, useEffect, useState } from 'react'
import {
	createTask as createTaskApi,
	deleteTask as deleteTaskApi,
	fetchTasks,
	updateTask as updateTaskApi,
} from '../api/tasks'

export function useTasks() {
	const [tasks, setTasks] = useState([])
	const [loading, setLoading] = useState(true)
	const [error, setError] = useState(null)

	const loadTasks = useCallback(async () => {
		setLoading(true)
		setError(null)
		try {
			const data = await fetchTasks()
			setTasks(data)
		} catch (err) {
			setError(err.message ?? 'タスクの取得に失敗しました')
		} finally {
			setLoading(false)
		}
	}, [])

	useEffect(() => {
		let cancelled = false

		async function init() {
			setLoading(true)
			setError(null)
			try {
				const data = await fetchTasks()
				if (!cancelled) {
					setTasks(data)
				}
			} catch (err) {
				if (!cancelled) {
					setError(err.message ?? 'タスクの取得に失敗しました')
				}
			} finally {
				if (!cancelled) {
					setLoading(false)
				}
			}
		}

		init()

		return () => {
			cancelled = true
		}
	}, [])

	const runMutation = useCallback(
		async (mutation) => {
			setLoading(true)
			setError(null)
			try {
				await mutation()
				await loadTasks()
			} catch (err) {
				setError(err.message ?? '操作に失敗しました')
				setLoading(false)
			}
		},
		[loadTasks],
	)

	const addTask = useCallback(
		async (title) => {
			const trimmed = title.trim()
			if (!trimmed) {
				setError('タイトルを入力してください')
				return
			}
			await runMutation(() => createTaskApi(trimmed))
		},
		[runMutation],
	)

	const toggleCompleted = useCallback(
		async (task) => {
			await runMutation(() =>
				updateTaskApi(task.id, { completed: !task.completed }),
			)
		},
		[runMutation],
	)

	const removeTask = useCallback(
		async (id) => {
			await runMutation(() => deleteTaskApi(id))
		},
		[runMutation],
	)

	return {
		tasks,
		loading,
		error,
		addTask,
		toggleCompleted,
		removeTask,
	}
}
