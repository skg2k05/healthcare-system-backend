import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../services/api";

export default function Login({ register = false }) {
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const title = register ? "Create patient account" : "Login";

  async function submit(event) {
    event.preventDefault();
    const fields = Object.fromEntries(new FormData(event.currentTarget));
    setPending(true);
    setError("");
    try {
      const endpoint = register ? "/api/auth/register" : "/api/auth/login";
      const { data } = await api.post(endpoint, fields);
      localStorage.setItem("token", data.token);
      localStorage.setItem("role", data.role);
      navigate(`/${data.role.toLowerCase()}-dashboard`);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to reach the appointment service.");
    } finally {
      setPending(false);
    }
  }

  return (
    <main className="login">
      <h1>Clinic appointments</h1>
      <h2>{title}</h2>
      <form onSubmit={submit}>
        {register && <label>Name <input name="name" autoComplete="name" required /></label>}
        <label>Email <input name="email" type="email" autoComplete="email" required /></label>
        <label>Password <input name="password" type="password" minLength={register ? 6 : undefined}
          autoComplete={register ? "new-password" : "current-password"} required /></label>
        {error && <div role="alert">{error}</div>}
        <button disabled={pending}>{title}</button>
      </form>
      <p><Link to={register ? "/login" : "/register"} onClick={() => setError("")}>
        {register ? "Back to login" : "Create a patient account"}
      </Link></p>
    </main>
  );
}
