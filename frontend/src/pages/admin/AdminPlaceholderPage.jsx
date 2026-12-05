import { Link } from "react-router-dom";

export default function AdminPlaceholderPage({ title }) {
  return (
    <section className="admin-content">
      <span className="eyebrow">ADMIN</span>
      <h1>{title}</h1>
      <p className="muted">Cấu trúc trang quản trị đã sẵn sàng. Các chức năng CRUD được hoàn thiện ở Câu E.</p>
      <Link className="button button-secondary" to="/admin">Quay lại tổng quan</Link>
    </section>
  );
}
