import { useState, useMemo } from "react";
import useLocalStorage from "./hooks/useLocalStorage.js";
import Stats from "./components/Stats.jsx";
import FilterBar from "./components/FilterBar.jsx";
import TaskList from "./components/TaskList.jsx";
import TaskEditor from "./components/TaskEditor.jsx";
import { seed, isOverdue, priorityRank, todayISO } from "./data.js";

export default function App() {
  const [tasks, setTasks] = useLocalStorage("taskshelf:tasks", seed);
  const [q, setQ] = useState("");
  const [filter, setFilter] = useState("All");
  const [sort, setSort] = useState("Due date");
  const [editing, setEditing] = useState(null);
  const [title, setTitle] = useState("");
  const [priority, setPriority] = useState("Medium");
  const [due, setDue] = useState(todayISO());
  const [toast, setToast] = useState("");

  const say = (m) => { setToast(m); setTimeout(() => setToast(""), 2000); };

  const add = (e) => {
    e.preventDefault();
    if (!title.trim()) return;
    setTasks([{ id: Date.now(), title: title.trim(), notes: "", priority, due, done: false, created: Date.now() }, ...tasks]);
    setTitle("");
    say("Task added");
  };

  const toggle = (id) => setTasks(tasks.map((t) => (t.id === id ? { ...t, done: !t.done } : t)));
  const remove = (t) => { setTasks(tasks.filter((x) => x.id !== t.id)); say("Task deleted"); };
  const save = (f) => { setTasks(tasks.map((t) => (t.id === f.id ? f : t))); setEditing(null); say("Changes saved"); };

  const shown = useMemo(() => {
    const list = tasks.filter((t) =>
      (filter === "All" || (filter === "Done" ? t.done : !t.done)) &&
      t.title.toLowerCase().includes(q.toLowerCase())
    );
    const by = {
      "Due date": (a, b) => (a.due || "9999").localeCompare(b.due || "9999"),
      Priority: (a, b) => priorityRank(a.priority) - priorityRank(b.priority),
      Newest: (a, b) => b.created - a.created,
    }[sort];
    return [...list].sort(by);
  }, [tasks, q, filter, sort]);

  const done = tasks.filter((t) => t.done).length;
  const overdue = tasks.filter(isOverdue).length;

  return (
    <div className="wrap">
      <header>
        <h1>Taskshelf</h1>
        <p className="sub">Plan what matters today, finish it, tick it off.</p>
      </header>

      <form className="add" onSubmit={add}>
        <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="What needs to be done?" aria-label="New task title" />
        <select value={priority} onChange={(e) => setPriority(e.target.value)} aria-label="Priority">
          <option>High</option><option>Medium</option><option>Low</option>
        </select>
        <input type="date" value={due} onChange={(e) => setDue(e.target.value)} aria-label="Due date" />
        <button className="btn" type="submit">Add task</button>
      </form>

      <Stats total={tasks.length} done={done} overdue={overdue} />
      <FilterBar q={q} setQ={setQ} filter={filter} setFilter={setFilter} sort={sort} setSort={setSort} />
      <TaskList tasks={shown} onToggle={toggle} onEdit={setEditing} onDelete={remove} />

      {editing && <TaskEditor key={editing.id} task={editing} onSave={save} onClose={() => setEditing(null)} />}
      {toast && <div className="toast" role="status">{toast}</div>}
    </div>
  );
}
