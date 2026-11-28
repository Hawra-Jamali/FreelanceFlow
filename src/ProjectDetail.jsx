import { useState } from "react";
import { niceDate } from "./App";

const MODELS = [
  { key: "WATERFALL", label: "Waterfall", icon: "▤", tone: "c0",
    text: "Five fixed phases in order: Requirements, Design, Development, Testing, Delivery. Best when the client's needs are clear. The plan is frozen once created." },
  { key: "INCREMENTAL", label: "Incremental", icon: "◫", tone: "c2",
    text: "Requirements first, then the work is delivered in increments (Design, Build, Test). Each increment goes to the client. You can add more increments later." },
  { key: "AGILE", label: "Agile", icon: "↻", tone: "c1",
    text: "Product backlog, then short sprints (Plan and build, Review and release). Best when the client keeps changing things. You can add sprints later." },
];

const today = () => new Date().toISOString().slice(0, 10);

export default function ProjectDetail({ projects, openId, clients, act, setPage }) {
  const p = projects.find((x) => x.id === openId);
  const [model, setModel] = useState("WATERFALL");
  const [start, setStart] = useState(today());
  const [cycles, setCycles] = useState(3);
  const [sprintDays, setSprintDays] = useState(14);
  const [days, setDays] = useState("");
  const [goals, setGoals] = useState("");
  const [newGoal, setNewGoal] = useState("");

  if (!p) {
    return (
      <div className="card">
        <p className="hint">Project not found.</p>
        <button className="btn btn-ghost btn-sm" onClick={() => setPage("projects")}>Back</button>
      </div>
    );
  }

  const client = clients.find((c) => c.id === p.clientId);

  const plan = () => {
    const params = { id: p.id, model, start, goals: goals.split("\n").map((s) => s.trim()).filter(Boolean).join("|") };
    if (model === "WATERFALL" && days.trim()) params.days = days.replace(/\s/g, "");
    if (model !== "WATERFALL") params.cycles = cycles;
    if (model === "AGILE") params.sprintDays = sprintDays;
    act("POST", "/projects/plan", params, "Project planned with " + MODELS.find((m) => m.key === model).label);
  };

  const remove = async () => {
    const r = await act("POST", "/projects/delete", { id: p.id });
    if (r) setPage("projects");
  };

  const cycleWord = p.model === "AGILE" ? "sprint" : "increment";
  const current = p.stages.findIndex((s) => !s.done);

  return (
    <>
      <button className="back" onClick={() => setPage("projects")}>← All projects</button>
      <div className="top">
        <div>
          <h1>{p.name}</h1>
          <p>{client ? client.name : p.clientId} · Due {niceDate(p.due)}{p.description ? " · " + p.description : ""}</p>
        </div>
        <button className="btn btn-danger btn-sm" onClick={remove}>Delete project</button>
      </div>

      {!p.planned && (
        <>
          <div className="sec-head" style={{ marginTop: 0 }}><h2>1. Choose a planning model</h2></div>
          <div className="models">
            {MODELS.map((m) => (
              <button key={m.key} className={"mcard" + (model === m.key ? " on" : "")} onClick={() => setModel(m.key)}>
                <div className={"ico " + m.tone}>{m.icon}</div>
                <h4>{m.label}</h4>
                <p>{m.text}</p>
              </button>
            ))}
          </div>

          <div className="sec-head"><h2>2. Plan it with {MODELS.find((m) => m.key === model).label}</h2></div>
          <div className="card">
            <div className="form">
              <div className="f2">
                <div className="field">
                  <label>Start date</label>
                  <input type="date" value={start} onChange={(e) => setStart(e.target.value)} />
                </div>
                {model === "WATERFALL" ? (
                  <div className="field">
                    <label>Phase lengths in days (optional, 5 numbers)</label>
                    <input value={days} onChange={(e) => setDays(e.target.value)} placeholder="3,4,8,4,2  (empty = auto split)" />
                  </div>
                ) : (
                  <div className="field">
                    <label>{model === "AGILE" ? "Number of sprints (1-6)" : "Number of increments (1-6)"}</label>
                    <input type="number" min="1" max="6" value={cycles} onChange={(e) => setCycles(e.target.value)} />
                  </div>
                )}
              </div>
              {model === "AGILE" && (
                <div className="field">
                  <label>Sprint length in days</label>
                  <input type="number" min="2" max="30" value={sprintDays} onChange={(e) => setSprintDays(e.target.value)} />
                </div>
              )}
              <div className="field">
                <label>Goals (optional, one per line, in order)</label>
                <textarea rows="4" value={goals} onChange={(e) => setGoals(e.target.value)}
                  placeholder={model === "WATERFALL" ? "Collect brief\nStoryboard\nFilm and edit\nClient review\nHand over" : "Rough cut\nColour and sound\nFinal delivery"} />
              </div>
              <p className="hint">After planning, the model is locked for this project.</p>
              <div className="row"><span className="spacer" />
                <button className="btn btn-lime" onClick={plan}>Create plan</button></div>
            </div>
          </div>
        </>
      )}

      {p.planned && (
        <>
          <div className="stats" style={{ gridTemplateColumns: "repeat(4,1fr)" }}>
            <div className="stat"><small>Model</small><b style={{ fontSize: 20 }}>{p.modelLabel}</b></div>
            <div className="stat"><small>Progress</small><b>{p.progress}%</b></div>
            <div className="stat"><small>Stages done</small><b>{p.doneStages}/{p.totalStages}</b></div>
            <div className="stat"><small>Deliveries</small><b>{p.deliveries}</b></div>
          </div>
          <div className="bar" style={{ margin: "14px 0 6px", background: "var(--line)" }}><div style={{ width: p.progress + "%" }} /></div>
          <p className="hint">Plan runs {niceDate(p.start)} to {niceDate(p.plannedEnd)}.
            {p.plannedEnd > p.due ? " The plan ends after the due date." : ""}</p>

          <div className="sec-head">
            <h2>Timeline</h2>
            <button className="btn btn-lime" disabled={p.finished} onClick={() => act("POST", "/projects/advance", { id: p.id })}>
              {p.finished ? "Project finished" : "Complete current stage"}
            </button>
          </div>
          <div className="tl">
            {p.stages.map((s, i) => (
              <div key={i} className={"st" + (s.done ? " done" : i === current ? " now" : "")}>
                <div style={{ flex: 1 }}>
                  <b>{s.name}</b>
                  <small>{niceDate(s.start)} to {niceDate(s.end)}{s.goal ? " · " + s.goal : ""}</small>
                </div>
                {s.delivery && <span className="badge good">Delivery</span>}
                {s.done && <span className="badge">Done</span>}
              </div>
            ))}
          </div>

          <div className="sec-head"><h2>Change the plan</h2></div>
          {p.model === "WATERFALL" ? (
            <div className="lock">Waterfall plans are frozen once created. Phases cannot be added.</div>
          ) : (
            <div className="card">
              <div className="row">
                <input className="field" style={{ flex: 1, padding: "11px 14px", borderRadius: 12, border: "1px solid var(--line)", background: "var(--bg)" }}
                  value={newGoal} onChange={(e) => setNewGoal(e.target.value)} placeholder={`Goal for the new ${cycleWord} (optional)`} />
                <button className="btn btn-dark" disabled={!p.canAddCycle}
                  onClick={async () => { const r = await act("POST", "/projects/addcycle", { id: p.id, goal: newGoal }); if (r) setNewGoal(""); }}>
                  Add {cycleWord}
                </button>
              </div>
              {!p.canAddCycle && <p className="hint" style={{ marginTop: 8 }}>This project cannot grow any further.</p>}
              <p className="hint" style={{ marginTop: 8 }}>The model ({p.modelLabel}) is locked for this project.</p>
            </div>
          )}
        </>
      )}
    </>
  );
}