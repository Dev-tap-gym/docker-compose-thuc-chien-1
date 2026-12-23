import React from "react";
import { toast } from "react-toastify";
import { API_BASE_URL, ACCESS_TOKEN } from "../constants/Connect";

export default function DocumentButton({ type, id }) {
    async function openDocument() {
        const tab = window.open("about:blank", "_blank");
        if (tab) tab.opener = null;
        try {
            const response = await fetch(`${API_BASE_URL}/document/${type}/${id}`, {
                headers: { Authorization: `Bearer ${localStorage.getItem(ACCESS_TOKEN)}` }
            });
            if (!response.ok || !response.headers.get("content-type")?.startsWith("application/pdf")) {
                throw new Error();
            }
            const url = URL.createObjectURL(await response.blob());
            if (tab) tab.location.replace(url);
            else {
                const link = document.createElement("a");
                link.href = url;
                link.download = `${type}-${id}.pdf`;
                link.click();
            }
            setTimeout(() => URL.revokeObjectURL(url), 60000);
        } catch {
            tab?.close();
            toast.error("Không thể mở tài liệu. Hãy kiểm tra quyền truy cập.");
        }
    }

    return <button type="button" className="btn btn-outline-success" onClick={openDocument}>Xem PDF</button>;
}
