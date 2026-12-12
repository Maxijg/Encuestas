import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter, Navigate, Route, Routes } from "react-router";
import "./index.css";
import ResponderEncuesta from "./ResponderEncuesta.jsx";
import RutaAdmin from "./admin/RutaAdmin.jsx";
import Login from "./admin/Login.jsx";
import Listado from "./admin/Listado.jsx";
import Editor from "./admin/Editor.jsx";

/**
 * Rutas:
 *   /e/:slug                    responder una encuesta (público, anónimo)
 *   /admin/login                login con Google
 *   /admin                      listado de encuestas
 *   /admin/encuestas/nueva      crear
 *   /admin/encuestas/:id        editar / ver
 * Netlify sirve index.html para cualquier ruta (public/_redirects).
 */
createRoot(document.getElementById("root")).render(
  <StrictMode>
    <BrowserRouter>
      <Routes>
        <Route path="/e/:slug" element={<ResponderEncuesta />} />
        <Route path="/admin/login" element={<Login />} />
        <Route path="/admin" element={<RutaAdmin />}>
          <Route index element={<Listado />} />
          <Route path="encuestas/nueva" element={<Editor />} />
          <Route path="encuestas/:id" element={<Editor />} />
        </Route>
        <Route path="*" element={<Navigate to="/admin" replace />} />
      </Routes>
    </BrowserRouter>
  </StrictMode>,
);
