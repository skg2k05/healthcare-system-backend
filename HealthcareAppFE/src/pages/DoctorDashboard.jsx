import { useEffect, useState } from "react";
import Visits from "./Visits";
import api from "../services/api";

function DoctorDashboard() {


  const [appointments, setAppointments] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    api.get(`/api/appointments/doctor/my?page=${page}&size=5`, { signal: controller.signal })
      .then(({ data }) => {
        setAppointments(data.content);
        setTotalPages(data.totalPages);
        setError("");
      })
      .catch(() => {
        if (!controller.signal.aborted) setError("Could not load appointments.");
      });
    return () => controller.abort();
  }, [page]);

  const handleStatusUpdate = async (id, status) => {
    setError("");
    try {
      const { data } = await api.patch(`/api/appointments/${id}/status`, { status });
      setAppointments(current => current.map(item => item.id === id ? data : item));
    } catch (err) {
      setError(err.response?.data?.message || "Could not update appointment.");
    }
  };

  return <main>
    <h1>Doctor schedule</h1>
    {error && <p role="alert">{error}</p>}
    <Visits items={appointments} doctor onChange={handleStatusUpdate} />
    <footer>
      <button disabled={!page} onClick={() => setPage(page - 1)}>Previous</button>
      Page {page + 1}
      <button disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Next</button>
    </footer>
  </main>;
}

export default DoctorDashboard;
