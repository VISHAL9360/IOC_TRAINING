export default function Stats({ total, done, overdue }) {
  const pct = total ? Math.round((done / total) * 100) : 0;
  return (
    <section className="stats" aria-label="Progress">
      <div className="tally">
        <span><b>{total - done}</b> to do</span>
        <span><b>{done}</b> done</span>
        <span className={overdue ? "late" : ""}><b>{overdue}</b> overdue</span>
      </div>
      <div className="progress" role="progressbar" aria-valuenow={pct} aria-valuemin="0" aria-valuemax="100">
        <div style={{ width: pct + "%" }} />
      </div>
      <p className="meta">{pct}% of tasks completed</p>
    </section>
  );
}
