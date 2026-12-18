import { useNavigate } from "react-router-dom";
import { loginAs, MOCK_USERS, useCurrentUser } from "../../services/authService.js";

export default function LoginPage() {
  const navigate = useNavigate();
  const currentUser = useCurrentUser();

  function handleLogin(username) {
    const user = loginAs(username);
    navigate(user.role === "Admin" ? "/admin" : "/products");
  }

  return (
    <section className="page-shell login-page">
      <div className="panel login-card">
        <h1>Chọn tài khoản mẫu</h1>
        <p className="muted">Đăng nhập giả lập để thực hành quản trị hoặc mua hàng.</p>
        <p className="notice notice-info" role="status">
          Tài khoản hiện tại <strong>{currentUser.fullName}</strong> ({currentUser.role})
        </p>
        <div className="mock-account-grid">
          {MOCK_USERS.map((user) => (
            <button
              key={user.username}
              type="button"
              className={`mock-account-btn ${currentUser.username === user.username ? "is-active" : ""}`}
              aria-pressed={currentUser.username === user.username}
              onClick={() => handleLogin(user.username)}
            >
              <strong>{user.fullName}</strong>
              <span>@{user.username} · {user.role}</span>
            </button>
          ))}
        </div>
      </div>
    </section>
  );
}
