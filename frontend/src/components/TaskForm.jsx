import { useState } from 'react'

export default function TaskForm({ onSubmit, disabled }) {
	const [title, setTitle] = useState('')

	const handleSubmit = async (event) => {
		event.preventDefault()
		await onSubmit(title)
		setTitle('')
	}

	return (
		<form className="task-form" onSubmit={handleSubmit}>
			<input
				type="text"
				className="task-form__input"
				placeholder="新しいタスク"
				value={title}
				onChange={(event) => setTitle(event.target.value)}
				disabled={disabled}
			/>
			<button type="submit" className="task-form__button" disabled={disabled}>
				追加
			</button>
		</form>
	)
}
