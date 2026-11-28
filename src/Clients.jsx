import { useState } from "react";

export default function Clients({ clients, projects, tasks, act }) {
  const [id, setId] = useState("");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");

  const add = async () => {
    const r = await act("POST", "/clients", { id, name, email }, "Client added");
    if (r) { setId(""); setName(""); setEmail(""); }
  };

  return (
    <>
      <div className="top"><div><h1>Clients</h1><p>{clients.length} clients</p></div></div>
      <div className="two" style={{ gridTemplateColumns: "1.6fr 1fr" }}>
        <div className="list">
          {clients.map((c) => (
            <div className="item" key={c.id}>
              <div className="avatar">{c.name.slice(0, 1).toUpperCase()}</div>
              <div style={{ flex: 1 }}><b>{c.name}</b><small>{c.email} · {c.id}</small></div>
              <span className="badge">{projects.filter((p) => p.clientId === c.id).length} projects</span>
              <span className="badge">{tasks.filter((t) => t.clientId === c.id && !t.done).length} open tasks</span>
            </div>
          ))}
        </div>
        <div className="card">
          <h3>Add client</h3>
          <div className="form">
            <div className="field"><label>ID</label><input value={id} onChange={(e) => setId(e.target.value)} placeholder="C105" /></div>
            <div className="field"><label>Name</label><input value={name} onChange={(e) => setName(e.target.value)} /></div>
            <div className="field"><label>Email</label><input value={email} onChange={(e) => setEmail(e.target.value)} /></div>
            <button className="btn btn-lime" onClick={add}>Add client</button>
          </div>
        </div>
      </div>
    </>
  );
}
