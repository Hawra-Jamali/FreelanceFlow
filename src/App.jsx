import { useEffect, useState, useCallback } from "react";
import { api } from "./api";
import ProjectDetail from "./ProjectDetail";
import Schedule from "./Schedule";
import Clients from "./Clients";
import "./index.css";
import "./theme.css";

const I = {
  home: "M3 11l9-8 9 8v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z",
  folder: "M3 6a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
  cal: "M7 2v3M17 2v3M3 9h18M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
  users: "M16 11a4 4 0 1 0-8 0 4 4 0 0 0 8 0zM4 21a8 8 0 0 1 16 0",
  undo: "M9 14L4 9l5-5M4 9h10a6 6 0 0 1 0 12h-3",
  redo: "M15 14l5-5-5-5M20 9H10a6 6 0 0 0 0 12h3",
  plus: "M12 5v14M5 12h14",
  moon: "M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z",
};
export const Icon = ({ n }) => (
  <svg width="18" height="18" style={{ flex: "none" }} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
    <path d={I[n]} />
  </svg>
);

const DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const iso = (d) => {
  const z = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`;
};
const mondayOf = (d) => {
  const x = new Date(d);
  x.setDate(x.getDate() - ((x.getDay() + 6) % 7));
  return x;
};
export const niceDate = (s) =>
  s ? new Date(s + "T00:00:00").toLocaleDateString(undefined, { day: "numeric", month: "short", year: "numeric" }) : "-";

export default function App() {
  const [page, setPage] = useState("dashboard");
  const [openId, setOpenId] = useState(null);
  const [clients, setClients] = useState([]);
  const [projects, setProjects] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [meetings, setMeetings] = useState([]);
  const [week, setWeek] = useState({ start: "", counts: [0, 0, 0, 0, 0, 0, 0] });
  const [toast, setToast] = useState(null);
  const [showNew, setShowNew] = useState(false);
  const [dark, setDark] = useState(false);

  const say = useCallback((text, err) => {
    setToast({ text, err });
    setTimeout(() => setToast(null), 2600);
  }, []);

  const load = useCallback(async () => {
    try {
      const [c, p, t, m, w] = await Promise.all([
        api("GET", "/clients"),
        api("GET", "/projects"),
        api("GET", "/tasks?view=all"),
        api("GET", "/meetings"),
        api("GET", "/stats/week"),
      ]);
      setClients(c); setProjects(p); setTasks(t); setMeetings(m); setWeek(w);
    } catch (e) {
      say("Cannot reach backend on port 8081", true);
    }
  }, [say]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { document.documentElement.dataset.theme = dark ? "dark" : "light"; }, [dark]);

  const act = async (method, path, params, okText) => {
    try {
      const r = await api(method, path, params);
      say(okText || r.message || "Done");
      await load();
      return r;
    } catch (e) {
      say(e.message, true);
      return null;
    }
  };

  const ctx = {
    clients, projects, tasks, meetings, week, act, say, load, setPage, openId, setOpenId,
    open: (id) => { setOpenId(id); setPage("detail"); },
  };

  const nav = [
    ["dashboard", "Dashboard", "home"],
    ["projects", "Projects", "folder"],
    ["schedule", "Schedule", "cal"],
    ["clients", "Clients", "users"],
  ];

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand"><i>F</i><span>FreelanceFlow</span></div>
        {nav.map(([k, label, ic]) => (
          <button
            key={k}
            className={"nav" + ((page === k || (page === "detail" && k === "projects")) ? " on" : "")}
            onClick={() => setPage(k)}
          >
            <Icon n={ic} /> {label}
          </button>
        ))}
        <div className="side-foot">
          <div className="side-card"><b>Deadline mode</b>Every project has its own plan and its own progress.</div>
          <button className="theme-btn" onClick={() => setDark(!dark)}><Icon n="moon" /> {dark ? "Light mode" : "Dark mode"}</button>
        </div>
      </aside>

      <main className="main">
        {page === "dashboard" && <Dashboard {...ctx} onNew={() => setShowNew(true)} />}
        {page === "projects" && <ProjectsPage {...ctx} onNew={() => setShowNew(true)} />}
        {page === "detail" && <ProjectDetail {...ctx} />}
        {page === "schedule" && <Schedule {...ctx} />}
        {page === "clients" && <Clients {...ctx} />}
      </main>

      {showNew && <NewProject clients={clients} act={act} onClose={() => setShowNew(false)} />}
      {toast && <div className={"toast" + (toast.err ? " err" : "")}>{toast.text}</div>}
    </div>
  );
}

function Placeholder({ title, setPage }) {
  return (
    <div className="card">
      <h3>{title}</h3>
      <p className="hint">This page comes in the next file.</p>
      <button className="btn btn-ghost btn-sm" style={{ marginTop: 12 }} onClick={() => setPage("dashboard")}>Back</button>
    </div>
  );
}

function TopBar({ title, sub, act, onNew }) {
  return (
    <div className="top">
      <div><h1>{title}</h1><p>{sub}</p></div>
      <div className="row">
        <button className="icon-btn" title="Undo" onClick={() => act("POST", "/undo")}><Icon n="undo" /></button>
        <button className="icon-btn" title="Redo" onClick={() => act("POST", "/redo")}><Icon n="redo" /></button>
        <button className="btn btn-lime" onClick={onNew}><Icon n="plus" /> New project</button>
      </div>
    </div>
  );
}

export function ProjectCard({ p, i, clients, open }) {
  const client = clients.find((c) => c.id === p.clientId);
  return (
    <div className={"pcard c" + (i % 5)} onClick={() => open(p.id)}>
      <div className="row">
        <span className={"badge" + (p.planned ? " dark" : " warn")}>{p.planned ? p.modelLabel : "Not planned"}</span>
        <span className="spacer" />
        <span className="meta">Due {niceDate(p.due)}</span>
      </div>
      <div>
        <h4>{p.name}</h4>
        <div className="meta">{client ? client.name : p.clientId}</div>
      </div>
      <div className="foot">
        <div className="line">
          <span>{p.planned ? `${p.doneStages} of ${p.totalStages} stages` : "Choose a planning model"}</span>
          <span>{p.progress}%</span>
        </div>
        <div className="bar"><div style={{ width: p.progress + "%" }} /></div>
      </div>
    </div>
  );
}

function Filters({ value, onChange }) {
  return (
    <div className="tabs">
      {["All", "Waterfall", "Incremental", "Agile", "Not planned"].map((t) => (
        <button key={t} className={"tab" + (value === t ? " on" : "")} onClick={() => onChange(t)}>{t}</button>
      ))}
    </div>
  );
}

const passes = (p, f) =>
  f === "All" || (f === "Not planned" ? !p.planned : p.planned && p.modelLabel === f);

function Dashboard(props) {
  const { projects, tasks, meetings, week, clients, onNew, act, open } = props;
  const [f, setF] = useState("All");
  const [sel, setSel] = useState(iso(new Date()));

  const monday = mondayOf(new Date());
  const strip = DAYS.map((d, i) => {
    const x = new Date(monday);
    x.setDate(x.getDate() + i);
    return { name: d, num: x.getDate(), key: iso(x) };
  });

  const total = week.counts.reduce((a, b) => a + b, 0);
  const max = Math.max(1, ...week.counts);
  const best = week.counts.indexOf(Math.max(...week.counts));
  const active = projects.filter((p) => p.planned && p.progress < 100).length;
  const done = projects.filter((p) => p.planned && p.progress === 100).length;
  const pendingTasks = tasks.filter((t) => !t.done).length;

  const dayMeet = meetings.filter((m) => m.start.slice(0, 10) === sel);
  const dayTasks = tasks.filter((t) => !t.done && t.deadline === sel);
  const clientName = (id) => (clients.find((c) => c.id === id) || {}).name || id;
  const shown = projects.filter((p) => passes(p, f));

  return (
    <>
      <TopBar title="Dashboard" sub="Your projects, each with its own plan and progress" act={act} onNew={onNew} />

      <div className="stats">
        <div className="stat"><small>Active projects</small><b>{active}</b></div>
        <div className="stat"><small>Delivered</small><b>{done}</b></div>
        <div className="stat"><small>Open tasks</small><b>{pendingTasks}</b></div>
        <div className="stat"><small>Meetings booked</small><b>{meetings.length}</b></div>
      </div>

      <div className="sec-head"><h2>My Projects</h2><Filters value={f} onChange={setF} /></div>
      <div className="grid-p">
        {shown.map((p, i) => (
          <ProjectCard key={p.id} p={p} i={i} clients={clients} open={open} />
        ))}
        {shown.length === 0 && <div className="empty">No projects here.</div>}
      </div>

      <div className="two" style={{ marginTop: 26 }}>
        <div className="card">
          <div className="row">
            <h3 style={{ margin: 0 }}>Weekly progress</h3>
            <span className="spacer" />
            <span className="badge good">{total} tasks done</span>
          </div>
          <p className="hint" style={{ margin: "4px 0 6px" }}>
            {total > 0 ? `Best day: ${DAYS[best]} with ${week.counts[best]}` : "No tasks completed this week yet"}
          </p>
          <div className="chart">
            {week.counts.map((n, i) => (
              <div className="col" key={i}>
                <span>{n || ""}</span>
                <div className={"bar-v" + (n === max && n > 0 ? " hot" : "")} style={{ height: (n / max) * 100 + "%" }} />
                <small>{DAYS[i]}</small>
              </div>
            ))}
          </div>
        </div>

        <div className="card">
          <h3>Today's agenda</h3>
          <div className="days">
            {strip.map((d) => (
              <button key={d.key} className={"day" + (sel === d.key ? " on" : "")} onClick={() => setSel(d.key)}>
                <small>{d.name}</small>{d.num}
              </button>
            ))}
          </div>
          <div className="agenda">
            {dayMeet.map((m) => (
              <div className="ag" key={"m" + m.id}>
                <div className="dot">◷</div>
                <div>
                  <b>{m.title}</b>
                  <small>{m.start.slice(11, 16)} - {m.end.slice(11, 16)} · {clientName(m.clientId)}</small>
                </div>
              </div>
            ))}
            {dayTasks.map((t) => (
              <div className="ag task" key={"t" + t.id}>
                <div className="dot">✓</div>
                <div style={{ flex: 1 }}>
                  <b>{t.title}</b>
                  <small>Task due · {clientName(t.clientId)}</small>
                </div>
                <button className="btn btn-ghost btn-sm" onClick={() => act("POST", "/tasks/complete", { id: t.id }, "Task completed")}>Done</button>
              </div>
            ))}
            {dayMeet.length + dayTasks.length === 0 && <div className="empty">Nothing planned for this day.</div>}
          </div>
        </div>
      </div>
    </>
  );
}

function ProjectsPage(props) {
  const { projects, clients, onNew, act, open } = props;
  const [f, setF] = useState("All");
  const list = projects.filter((p) => passes(p, f));
  return (
    <>
      <TopBar title="Projects" sub="Open a project to choose its planning model" act={act} onNew={onNew} />
      <Filters value={f} onChange={setF} />
      <div className="grid-p" style={{ marginTop: 18 }}>
        {list.map((p, i) => <ProjectCard key={p.id} p={p} i={i} clients={clients} open={open} />)}
        {list.length === 0 && <div className="empty">No projects here.</div>}
      </div>
    </>
  );
}

function NewProject({ clients, act, onClose }) {
  const [name, setName] = useState("");
  const [clientId, setClientId] = useState(clients[0] ? clients[0].id : "");
  const [due, setDue] = useState("");
  const [description, setDescription] = useState("");

  const save = async () => {
    const r = await act("POST", "/projects", { name, clientId, due, description }, "Project created");
    if (r) onClose();
  };

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h3>New project</h3>
        <div className="form">
          <div className="field">
            <label>Name</label>
            <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Promo video campaign" />
          </div>
          <div className="f2">
            <div className="field">
              <label>Client</label>
              <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
                {clients.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Due date</label>
              <input type="date" value={due} onChange={(e) => setDue(e.target.value)} />
            </div>
          </div>
          <div className="field">
            <label>Description</label>
            <textarea rows="3" value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>
          <p className="hint">You choose the planning model after creating, inside the project.</p>
          <div className="row">
            <span className="spacer" />
            <button className="btn btn-ghost" onClick={onClose}>Cancel</button>
            <button className="btn btn-lime" onClick={save}>Create</button>
          </div>
        </div>
      </div>
    </div>
  );
}