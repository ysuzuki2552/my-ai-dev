import { useTasks } from '../hooks/useTasks'
import TaskForm from './TaskForm'
import TaskItem from './TaskItem'
import './TaskList.css'

export default function TaskList() {
	const { tasks, loading, error, addTask, toggleCompleted, removeTask } =
		useTasks()

	const isInitialLoading = loading && tasks.length === 0 && !error

	return (
		<section className="task-list">
			<h1>タスク一覧</h1>

			{error && <p className="task-list__message task-list__message--error">{error}</p>}

			{loading && <p className="task-list__message">読み込み中...</p>}

			<TaskForm onSubmit={addTask} disabled={loading} />

			{isInitialLoading ? null : tasks.length === 0 ? (
				<p className="task-list__message">タスクがありません</p>
			) : (
				<ul className="task-list__items">
					{tasks.map((task) => (
						<TaskItem
							key={task.id}
							task={task}
							onToggle={toggleCompleted}
							onDelete={removeTask}
							disabled={loading}
						/>
					))}
				</ul>
			)}
		</section>
	)
}
