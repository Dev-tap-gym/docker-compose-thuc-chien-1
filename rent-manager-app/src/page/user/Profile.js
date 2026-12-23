import ImageInput from "../../common/ImageInput";
import React, { useState, useEffect } from "react";
import Footer from "../../common/Footer";
import SidebarNav from "./SidebarNav";
import Header from "../../common/Header";
import { Navigate } from "react-router-dom";
import { toast } from "react-toastify";
import AuthService from "../../services/axios/AuthService";


const UserProfile = (props) => {
    const { authenticated, role, loadCurrentUser, currentUser, location, onLogout } = props;

    const [imageFile, setImageFile] = useState(null);
    const [address, setAddress] = useState(currentUser?.address);

    const handleAddressChange = (event) => {
        setAddress(event.target.value);
    };


    const handleSubmit = (event) => {
        const form = event.currentTarget;
        const formData = new FormData();
        if (imageFile) formData.append('file', imageFile);
        formData.append('address', address);

        event.preventDefault();
        // Handle form submission

        AuthService.uploadProfile(formData).then(response => {
            setImageFile(null);
            form.elements.file.value = "";
            toast.success("Cập nhật thông tin cá nhân thành công.");
            loadCurrentUser();
        }).catch(error => {
            toast.error(error.response?.data?.message || error.message || 'Oops! Có điều gì đó xảy ra. Vui lòng thử lại!');
        }
        )
    };

    if (!authenticated) {
        return <Navigate
            to={{
                pathname: "/login",
                state: { from: location }
            }} />;
    }

    return (
        <>
            <Header authenticated={authenticated} currentUser={currentUser} onLogout={onLogout} />
            <div style={{ marginTop: "140px" }}>
            </div>
            <main id="main">
                <div className="wrapper">
                    <nav id="sidebar" className="sidebar js-sidebar">
                        <div className="sidebar-content js-simplebar">
                            <a className="sidebar-brand" href="index.html">
                                <span className="align-middle"></span>
                            </a>
                            <SidebarNav />
                        </div>
                    </nav>

                    <div className="main">

                        <main style={{ margin: "20px 20px 20px 20px" }}>
                            <div className="profile-info">
                                <div className="profile-avatar">
                                    {
                                        currentUser && currentUser.imageUrl ? (
                                            <img src={currentUser.imageUrl} alt={currentUser.name} style={{ width: "150px" }} />
                                        ) : (
                                            <div className="text-avatar" style={{ width: "150px" }}>
                                                <span style={{ width: "150px" }}>{currentUser && currentUser.name && currentUser.name[0]}</span>
                                            </div>
                                        )
                                    }
                                </div>
                                <div className="profile-name">
                                    <h2>{currentUser && currentUser.name}</h2>
                                    <p className="profile-email">{currentUser && currentUser.email}</p>
                                </div>
                            </div>

                            <div class="card">
                                <div class="card-body">
                                    <form onSubmit={handleSubmit}>
                                        <div class="row">
                                            <div class="mb-3 col-md-6">
                                                <label class="form-label">Email</label>
                                                <input type="email" className="form-control" name='email' value={currentUser && currentUser.email} id="inputEmail4" placeholder="Email" disabled />
                                            </div>
                                            <div class="mb-3 col-md-6">
                                                <label class="form-label" >Số điện thoại</label>
                                                <input type="text" className="form-control" name='phone' value={currentUser && currentUser.phone} id="inputPassword4" placeholder="Số điện thoại" disabled />
                                            </div>
                                        </div>
                                        <div class="mb-3">
                                            <label class="form-label" for="inputAddress">Họ và Tên</label>
                                            <input type="text" className="form-control" name='name' value={currentUser && currentUser.name} id="inputAddress" placeholder="Peter Parker" disabled />
                                        </div>
                                        <div class="mb-3">
                                            <label class="form-label" for="inputAddress">Địa chỉ</label>
                                            <input type="text" className="form-control" name='address'
                                                value={address}
                                                onChange={handleAddressChange}
                                                id="inputAddress" placeholder="Peter Parker" />
                                        </div>
                                        <div class="mb-3">
                                            <label class="form-label">Tải Hình Ảnh</label>
                                            <ImageInput onSelect={files => setImageFile(files[0])} />
                                        </div>
                                        <button type="submit" class="btn btn-primary">Submit</button>
                                    </form>
                                </div>
                            </div>
                        </main>
                    </div>
                </div>
            </main>
            <Footer />
        </>
    );
};

export default UserProfile;
