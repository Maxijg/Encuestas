import { Navigate, Outlet, Link, useNavigate } from "react-router";
import { cerrarSesion, sesionActual } from "../sesion";
import "./admin.css";

/** Envuelve las páginas de /admin: sin sesión vigente, manda al login. */
function RutaAdmin() {
  const navegar = useNavigate();
  const sesion = sesionActual();
  if (!sesion) return <Navigate to="/admin/login" replace />;

  const salir = () => {
    cerrarSesion();
    navegar("/admin/login");
  };

  return (
    <div className="admin">
      <header className="admin-barra">
        <Link to="/admin" className="admin-marca">Encuestas</Link>
        <div>
          <span className="admin-email">{sesion.email}</span>
          <button type="button" className="boton secundario" onClick={salir}>Salir</button>
        </div>
      </header>
      <main className="admin-contenido">
        <Outlet />
      </main>
    </div>
  );
}

export default RutaAdmin;
