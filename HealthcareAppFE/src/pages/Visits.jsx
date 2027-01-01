export default function Visits({ items, doctor = false, onChange }) {
  return <section>
    <h2>{doctor ? "Patient visits" : "My appointments"}</h2>
    {!items.length && <p>No appointments found.</p>}
    {items.map(item => <article key={item.id}>
      <div>
        <strong>{doctor ? item.patientEmail : item.doctorName}</strong>
        <small>{item.specialization} · {new Date(item.appointmentDate).toLocaleString()}</small>
      </div>
      <span className={item.status}>{item.status}</span>
      {item.status === "BOOKED" && <>
        {doctor && <button onClick={() => onChange(item.id, "COMPLETED")}>Mark Completed</button>}
        <button className="secondary" onClick={() => onChange(item.id, "CANCELLED")}>Cancel appointment</button>
      </>}
    </article>)}
  </section>;
}
