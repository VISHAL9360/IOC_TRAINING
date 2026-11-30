import { formatDate, isOverdue } from "../data.js";

export default function TaskItem({ task, onToggle, onEdit, onDelete }) {
  const late = isOverdue(task);
  return (
    <li className={"task" + (task.done ? " done" : "")}>
      <input type="checkbox" checked={task.done} onChange={() => onToggle(task.id)} aria-label={"Mark " + task.title + " as done"} />
      <div className="body">
        <div className="title">{task.title}</div>
        <div className="meta">
          <span className={"dot p-" + task.priority} /> {task.priority}
          <span className={late ? "late" : ""}> · {late ? "Overdue, " : "Due "}{formatDate(task.due)}</span>
          {task.notes && <span> · {task.notes}</span>}
        </div>
      </div>
      <button className="btn ghost sm" onClick={() => onEdit(task)}>Edit</button>
      <button className="btn danger sm" onClick={() => onDelete(task)} aria-label={"Delete " + task.title}>Delete</button>
    </li>
  );
}
