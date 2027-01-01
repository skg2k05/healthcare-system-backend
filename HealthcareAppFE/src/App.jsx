import AdminDashboard from "./pages/AdminDashboard";
import "./clinic.css";
import { BrowserRouter, Navigate, Routes, Route } from "react-router-dom";
import Login from "./pages/Login";
import CitizenDashboard from "./pages/CitizenDashboard";
import DoctorDashboard from "./pages/DoctorDashboard";

function RequireRole({ role, children }) {
  function logout() {
    localStorage.removeItem("token");
    localStorage.removeItem("role");
    window.location.replace("/login");
  }
  return localStorage.getItem("token") && localStorage.getItem("role") === role
    ? <><header><b>Clinic appointments</b><button className="secondary" onClick={logout}>Logout</button></header>{children}</>
    : <Navigate to="/login" replace />;
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/admin-dashboard" element={<RequireRole role="ADMIN"><AdminDashboard /></RequireRole>} />
        <Route path="/" element={<Login />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Login register />} />
        <Route path="/citizen-dashboard" element={
          <RequireRole role="CITIZEN"><CitizenDashboard /></RequireRole>
        } />
        <Route path="/doctor-dashboard" element={
          <RequireRole role="DOCTOR"><DoctorDashboard /></RequireRole>
        } />
      </Routes>
    </BrowserRouter>
  );
}
