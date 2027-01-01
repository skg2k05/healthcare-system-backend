import { useEffect, useState } from "react";
import Visits from "./Visits";
import api from "../services/api";

function CitizenDashboard() {

  const [appointments, setAppointments] = useState([]);
  const [doctors, setDoctors] = useState([]);

  const [doctorId, setDoctorId] = useState("");
  const [appointmentDate, setAppointmentDate] = useState("");

  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([api.get("/api/appointments/my", options), api.get("/api/doctors", options)])
      .then(([visits, directory]) => {
        setAppointments(visits.data);
        setDoctors(directory.data);
      })
      .catch(() => {
        if (!controller.signal.aborted) setError("Could not load appointments and doctors.");
      });
    return () => controller.abort();
  }, []);

  const [day, setDay] = useState("");
  const [slots, setSlots] = useState(null);
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    if (!doctorId || !day) return;
    const controller = new AbortController();
    api.get(`/api/doctors/${doctorId}/slots`, { params: { date: day }, signal: controller.signal })
      .then(({ data }) => setSlots(data))
      .catch(() => {
        if (!controller.signal.aborted) setError("Unable to load available times.");
      });
    return () => controller.abort();
  }, [doctorId, day, appointments, refresh]);

  function clearSelection() {
    setSlots(null);
    setAppointmentDate("");
    setError("");
  }

  const handleBooking = async (event) => {
    event.preventDefault();
    setError("");
    try {
      const { data } = await api.post("/api/appointments", { doctorId: Number(doctorId), appointmentDate });
      setAppointments(current => [...current, data]);
      setDoctorId("");
      setAppointmentDate("");
    } catch (err) {
      clearSelection();
      setRefresh(value => value + 1);
      setError(err.response?.data?.message || "Could not book appointment.");
    }
  };

  const handleCancel = async (id) => {
    setError("");
    try {
      const { data } = await api.patch(`/api/appointments/${id}/cancel`);
      setAppointments(current => current.map(item => item.id === id ? data : item));
    } catch (err) {
      setError(err.response?.data?.message || "Could not cancel appointment.");
    }
  };

  return <main>
    <h1>Patient dashboard</h1>
    {error && <p role="alert">{error}</p>}
    <section>
      <h2>Book a visit</h2>
      <form onSubmit={handleBooking}>
        <div className="fields">
          <label>Doctor<select required value={doctorId} onChange={e => { clearSelection(); setDoctorId(e.target.value); }}>
            <option value="">Select a doctor</option>
            {doctors.map(d => <option key={d.id} value={d.id}>{d.name} · {d.specialization}</option>)}
          </select></label>
          <label>Visit date<input type="date" value={day} required
            onChange={e => { clearSelection(); setDay(e.target.value); }} /></label>
        </div>
        {doctorId && day && slots && <div>
          <p>{slots.length ? "Available times · 30 minutes per visit" : "No openings on this date. Try another day."}</p>
          <div className="slots">{slots.map(time =>
            <button key={time} type="button" aria-pressed={time === appointmentDate}
              onClick={() => setAppointmentDate(time)}>{time.slice(11, 16)}</button>
          )}</div>
        </div>}
        <button disabled={!appointmentDate}>Confirm Booking</button>
      </form>
    </section>
    <Visits items={appointments} onChange={handleCancel} />
  </main>;
}

export default CitizenDashboard;
