import React from "react";
import { toast } from "react-toastify";

const supportedTypes = ["image/jpeg", "image/png", "image/webp"];

export default function ImageInput({ multiple = false, onSelect }) {
    const handleChange = (event) => {
        const files = Array.from(event.target.files);
        if (files.some(file => !supportedTypes.includes(file.type) || !file.size || file.size > 10 * 1024 * 1024)) {
            toast.error("Chọn ảnh JPEG, PNG hoặc WebP, tối đa 10 MB mỗi ảnh.");
            event.target.value = "";
            onSelect([]);
            return;
        }
        onSelect(files);
    };

    return (
        <input className="form-control" type="file" name={multiple ? "files" : "file"}
            accept={supportedTypes.join(",")} multiple={multiple} onChange={handleChange} />
    );
}
