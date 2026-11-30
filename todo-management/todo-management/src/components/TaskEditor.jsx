import { useState } from "react";
import { PRIORITIES } from "../data.js";

export default function TaskEditor({ task, onSave, onClose }) {
  const [f, setF] = useState(task);
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  return (
    <div className="panel-bg" onClick={onClose}>
      <aside className="panel" role="dialog" aria-label="Edit task" onClick={(e) => e.stopPropagation()}>
        <h2>Edit task</h2>
        <label>Title<input value={f.title} onChange={set("title")} autoFocus /></label>
        <label>Notes<input value={f.notes} onChange={set("notes")} placeholder="Optional details" /></label>
        <label>Priority
          <select value={f.priority} onChange={set("priority")}>
            {PRIORITIES.map((p) => <option key={p}>{p}</option>)}
          </select>
        </label>
        <label>Due date<input type="date" value={f.due} onChange={set("due")} /></label>
        <div className="actions">
          <button className="btn" disabled={!f.title.trim()} onClick={() => onSave(f)}>Save changes</button>
          <button className="btn ghost" onClick={onClose}>Cancel</button>
        </div>
      </aside>
    </div>
  );
}
