import { FILTERS, SORTS } from "../data.js";

export default function FilterBar({ q, setQ, filter, setFilter, sort, setSort }) {
  return (
    <div className="bar">
      <input type="search" placeholder="Search tasks" aria-label="Search tasks" value={q} onChange={(e) => setQ(e.target.value)} />
      <div className="chips">
        {FILTERS.map((f) => (
          <button key={f} className="chip" aria-pressed={filter === f} onClick={() => setFilter(f)}>{f}</button>
        ))}
      </div>
      <select aria-label="Sort tasks" value={sort} onChange={(e) => setSort(e.target.value)}>
        {SORTS.map((s) => <option key={s} value={s}>Sort: {s}</option>)}
      </select>
    </div>
  );
}
