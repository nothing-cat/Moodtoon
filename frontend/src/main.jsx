import React from "react";
import ReactDOM from "react-dom/client";
import { createBrowserRouter, RouterProvider } from "react-router-dom";
import App from "./App.jsx";
import { AuthProvider } from "./context/AuthContext.jsx";

import "./styles/animations.css";
import "./styles/reset.css";
import "./styles/global.css";
import "./styles/responsive.css";
import "./styles/variables.css";


// Data Router가 메뉴 이동과 브라우저 뒤로 가기를 함께 보호합니다.
const router = createBrowserRouter([
  { path: '*', element: <AuthProvider><App /></AuthProvider> },
]);

ReactDOM.createRoot(document.getElementById("root")).render(
  <React.StrictMode><RouterProvider router={router} /></React.StrictMode>
);
