import { useState } from "react";

const DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const START_H = 8, END_H = 20, ROW = 52;
const z = (n) => String(n).padStart(2, "0");
const iso = (d) => `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`;
const mondayOf = (d) => { const x = new Date(d); x.setHours(0, 0, 0, 0); x.setDate(x.getDate() - ((x.getDay() + 6) % 7)); return x; };
const mins = (t) => Number(t.slice(11, 13)) * 60 + Number(t.slice(14, 16));

export default function Schedule({ meetings, clients, tasks, act }) {
  const [monday, setMonday] = useState(mondayOf(new Date()));
  const [show, setShow] = useState(false);
  const [title, setTitle] = useState("");
  const [clientId, setClientId] = useState(clients[0] ? clients[0].id : "");
  const [date, setDate] = useState(iso(new Date()));
  const [from, setFrom] = useState("10:00");
  const [to, setTo] = useState("11:00");

  const week = DAYS.map((d, i) => { const x = new Date(monday); x.setDate(x.getDate() + i); return { name: d, num: x.getDate(), key: iso(x) }; });
  const todayKey = iso(new Date());
  const shift = (n) => { const x = new Date(monday); x.setDate(x.getDate() + n); setMonday(x); };
  const hours = []; for (let h = START_H; h < END_H; h++) hours.push(h);
  const nameOf = (id) => (clients.find((c) => c.id === id) || {}).name || id;
  const label = `${week[0].key} to ${week[6].key}`;

  const up = [...meetings].filter((m) => m.start.slice(0, 10) >= todayKey).sort((a, b) => a.start.localeCompare(b.start)).slice(0, 4);
  const deadlines = tasks.filter((t) => !t.done).sort((a, b) => a.deadline.localeCompare(b.deadline)).slice(0, 5);

  const book = async () => {
    const r = await act("POST", "/meetings", { title, clientId, start: `${date}T${from}`, end: `${date}T${to}` }, "Meeting booked");
    if (r) { setShow(false); setTitle(""); }
  };

  return (
    <>
      <div className="top">
        <div><h1>Schedule</h1><p>{label}</p></div>
        <div className="row">
          <button className="icon-btn" onClick={() => shift(-7)}>‹</button>
          <button className="btn btn-ghost btn-sm" onClick={() => setMonday(mondayOf(new Date()))}>This week</button>
          <button className="icon-btn" onClick={() => shift(7)}>›</button>
          <button className="btn btn-lime" onClick={() => setShow(true)}>Book meeting</button>
        </div>
      </div>

      <div className="two" style={{ gridTemplateColumns: "2.2fr 1fr" }}>
        <div style={{ overflowX: "auto" }}>
          <div className="cal">
            <div className="h" />
            {week.map((d) => <div key={d.key} className={"h" + (d.key === todayKey ? " today" : "")}>{d.name} {d.num}</div>)}
            {hours.map((h) => (
              <Row key={h} h={h} week={week} meetings={meetings} nameOf={nameOf} act={act} />
            ))}
          </div>
        </div>

        <div style={{ display: "grid", gap: 16, alignContent: "start" }}>
          <div className="card">
            <h3>Next up</h3>
            <div className="agenda">
              {up.map((m, i) => (
                <div className={"ag"} key={m.id} style={i === 0 ? { background: "var(--lime)", color: "#15171c" } : {}}>
                  <div className="dot">◷</div>
                  <div><b>{m.title}</b><small style={i === 0 ? { color: "#15171c" } : {}}>{m.start.slice(0, 10)} · {m.start.slice(11, 16)} · {nameOf(m.clientId)}</small></div>
                </div>
              ))}
              {up.length === 0 && <div className="empty">No upcoming meetings.</div>}
            </div>
          </div>
          <div className="card">
            <h3>Upcoming deadlines</h3>
            <div className="agenda">
              {deadlines.map((t) => (
                <div className="ag task" key={t.id}>
                  <div className="dot">✓</div>
                  <div><b>{t.title}</b><small>Due {t.deadline} · {nameOf(t.clientId)}</small></div>
                </div>
              ))}
              {deadlines.length === 0 && <div className="empty">No open tasks.</div>}
            </div>
          </div>
        </div>
      </div>

      {show && (
        <div className="overlay" onClick={() => setShow(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3>Book a meeting</h3>
            <div className="form">
              <div className="field"><label>Title</label><input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Client sync" /></div>
              <div className="field"><label>Client</label>
                <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
                  {clients.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select></div>
              <div className="field"><label>Date</label><input type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
              <div className="f2">
                <div className="field"><label>From</label><input type="time" value={from} onChange={(e) => setFrom(e.target.value)} /></div>
                <div className="field"><label>To</label><input type="time" value={to} onChange={(e) => setTo(e.target.value)} /></div>
              </div>
              <p className="hint">If the time overlaps another meeting, the server refuses it.</p>
              <div className="row"><span className="spacer" />
                <button className="btn btn-ghost" onClick={() => setShow(false)}>Cancel</button>
                <button className="btn btn-lime" onClick={book}>Book</button></div>
            </div>
          </div>
        </div>
      )}
    </>
  );
}

function Row({ h, week, meetings, nameOf, act }) {
  const tones = ["var(--p0)", "var(--p2)", "var(--p1)", "var(--p3)", "var(--p4)"];
  return (
    <>
      <div className="t">{z(h)}:00</div>
      {week.map((d) => (
        <div className="c" key={d.key}>
          {meetings
            .filter((m) => m.start.slice(0, 10) === d.key && Math.floor(mins(m.start) / 60) === h)
            .map((m) => {
              const top = ((mins(m.start) % 60) / 60) * ROW;
              const height = Math.max(24, ((mins(m.end) - mins(m.start)) / 60) * ROW - 2);
              return (
                <div key={m.id} className="ev" title="Click to cancel"
                  style={{ top, height, background: tones[m.id % 5] }}
                  onClick={() => act("POST", "/meetings/cancel", { id: m.id })}>
                  {m.title}<small>{m.start.slice(11, 16)}-{m.end.slice(11, 16)} · {nameOf(m.clientId)}</small>
                </div>
              );
            })}
        </div>
      ))}
    </>
  );
}
