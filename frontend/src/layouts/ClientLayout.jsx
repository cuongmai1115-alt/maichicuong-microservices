import { Outlet } from "react-router-dom";
import Header from "../components/Header.jsx";

export default function ClientLayout() {
  return (
    <div className="app-frame">
      <Header />
      <main className="client-main">
        <Outlet />
      </main>
      <footer className="site-footer">
        <span>ShopOnline</span>
        <span>Đồ án Spring Boot &amp; Microservices</span>
      </footer>
    </div>
  );
}
