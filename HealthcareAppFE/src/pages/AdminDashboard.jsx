import { useEffect, useState } from "react";
import api from "../services/api";

const directory = "/api/admin/doctors";

function Schedule({ doctor, onSave }) {
  function submit(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    onSave(doctor.id, {
      startHour: Number(fields.get("startHour")),
      endHour: Number(fields.get("endHour")),
      accepting: fields.has("accepting"),
    });
  }

  return <form className="shift" onSubmit={submit}>
    <div><strong>{doctor.name}</strong><small>{doctor.specialization} · {doctor.email}</small></div>
    <label>Start hour<input type="number" name="startHour" required min="0" max="23" defaultValue={doctor.startHour} /></label>
    <label>End hour<input type="number" name="endHour" required min="1" max="24" defaultValue={doctor.endHour} /></label>
    <label><input type="checkbox" name="accepting" defaultChecked={doctor.accepting} /> Accept bookings</label>
    <button>Save hours</button>
  </form>;
}

export default function AdminDashboard() {
  const [doctors, setDoctors] = useState([]);
  const [notice, setNotice] = useState("");

  useEffect(() => {
    api.get(directory).then(({ data }) => setDoctors(data))
      .catch(() => setNotice("Unable to load doctors."));
  }, []);

  async function create(event) {
    event.preventDefault();
    const form = event.currentTarget;
    try {
      const { data } = await api.post(directory, Object.fromEntries(new FormData(form)));
      setDoctors(items => [...items, data]);
      form.reset();
      setNotice(`${data.name} added. Default hours are 09:00 to 17:00.`);
    } catch (err) {
      setNotice(err.response?.data?.message || "Unable to add doctor.");
    }
  }

  async function save(id, shift) {
    try {
      const { data } = await api.put(`${directory}/${id}/schedule`, shift);
      setDoctors(items => items.map(item => item.id === id ? data : item));
      setNotice(`Schedule saved for ${data.name}.`);
    } catch (err) {
      setNotice(err.response?.data?.message || "Unable to save schedule.");
    }
  }

  return <main>
    <h1>Clinic administration</h1>
    {notice && <p role="status">{notice}</p>}
    <section>
      <h2>New doctor</h2>
      <form className="create" onSubmit={create}>
        <label>Full name<input name="name" required /></label>
        <label>Specialty<input name="specialization" required /></label>
        <label>Email<input name="email" type="email" required /></label>
        <label>Password<input name="password" type="password" minLength={12} maxLength={72} autoComplete="new-password" required /></label>
        <button>Add doctor</button>
      </form>
    </section>
    <section>
      <h2>Daily schedules · {doctors.length} doctors</h2>
      <p>Use 24-hour clinic time. Pausing bookings keeps existing visits on the calendar.</p>
      {doctors.map(d => <Schedule key={d.id} doctor={d} onSave={save} />)}
    </section>
  </main>;
}
