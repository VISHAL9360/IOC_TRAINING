export const PRIORITIES = ["High", "Medium", "Low"];
export const FILTERS = ["All", "Active", "Done"];
export const SORTS = ["Due date", "Priority", "Newest"];

const rank = { High: 0, Medium: 1, Low: 2 };
export const priorityRank = (p) => rank[p];

export const todayISO = () => new Date().toISOString().slice(0, 10);
export const isOverdue = (t) => !t.done && t.due && t.due < todayISO();

export const formatDate = (iso) =>
  iso ? new Date(iso + "T00:00:00").toLocaleDateString("en-IN", { day: "numeric", month: "short" }) : "No date";

export const seed = [
  { id: 1, title: "Finish project report", notes: "Add the final charts.", priority: "High", due: "2026-12-02", done: false, created: 1 },
  { id: 2, title: "Pay electricity bill", notes: "", priority: "Medium", due: "2026-11-28", done: false, created: 2 },
  { id: 3, title: "Book train tickets for Pongal", notes: "Chennai to Madurai", priority: "High", due: "2026-12-10", done: false, created: 3 },
  { id: 4, title: "Reply to client emails", notes: "", priority: "Low", due: "2026-11-30", done: true, created: 4 },
];
