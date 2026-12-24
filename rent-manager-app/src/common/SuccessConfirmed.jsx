import React, { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { changeConfirmedStatus } from "../services/fetch/ApiUtils";
import "./ForgotPassword.css";

export default function SuccessConfirmed() {
    const token = useLocation().hash.slice(1);
    const [status, setStatus] = useState(token ? "ready" : "failed");

    async function confirm() {
        setStatus("pending");
        try {
            await changeConfirmedStatus({ token });
            window.history.replaceState(null, "", "/confirm-email");
            setStatus("success");
        } catch {
            setStatus("failed");
        }
    }

    return (
        <main className="content container text-center">
            <h3>Xác thực tài khoản</h3>
            {status === "success" ? (
                <p>Tài khoản đã được xác thực. <Link to="/">Về trang chủ để đăng nhập</Link></p>
            ) : status === "failed" ? (
                <p>Không thể xác thực tài khoản. <Link to="/forgot-password">Yêu cầu liên kết mới</Link></p>
            ) : (
                <button className="btn btn-primary" disabled={status === "pending"} onClick={confirm}>
                    {status === "pending" ? "Đang xác thực…" : "Xác nhận địa chỉ email"}
                </button>
            )}
        </main>
    );
}
