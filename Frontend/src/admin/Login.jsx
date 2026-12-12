import { useState } from "react";
import { useNavigate } from "react-router";
import { GoogleLogin, GoogleOAuthProvider } from "@react-oauth/google";
import { ErrorApi, loginConGoogle } from "../api";
import { guardarSesion } from "../sesion";
import "./admin.css";

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;

/**
 * Login del admin con Google. El botón devuelve un ID token que el backend verifica;
 * si el email está en ADMIN_EMAILS, el backend devuelve un JWT de sesión. Ver ADR 003.
 */
function Login() {
  const navegar = useNavigate();
  const [error, setError] = useState(null);

  if (!CLIENT_ID) {
    return (
      <div className="login">
        <h1>Administración</h1>
        <p className="error">
          Falta configurar <code>VITE_GOOGLE_CLIENT_ID</code> (ver docs/desarrollo-local.md).
        </p>
      </div>
    );
  }

  const alIngresar = async ({ credential }) => {
    setError(null);
    try {
      guardarSesion(await loginConGoogle(credential));
      navegar("/admin");
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No se pudo conectar con el servidor");
    }
  };

  return (
    <GoogleOAuthProvider clientId={CLIENT_ID}>
      <div className="login">
        <h1>Administración de encuestas</h1>
        <p>Ingresá con la cuenta de Google autorizada.</p>
        <GoogleLogin onSuccess={alIngresar} onError={() => setError("Google no devolvió credenciales")} />
        {error && <p className="error">{error}</p>}
      </div>
    </GoogleOAuthProvider>
  );
}

export default Login;
