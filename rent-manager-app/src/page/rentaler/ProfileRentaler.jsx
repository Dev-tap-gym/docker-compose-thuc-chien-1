import ImageInput from "../../common/ImageInput";
import { useState } from "react";
import Nav from "./Nav";
import SidebarNav from "./SidebarNav";
import "../../assets/css/Profile.css";
import { Navigate } from "react-router-dom";
import { toast } from "react-toastify";
import AuthService from "../../services/axios/AuthService";

const ProfileRentaler = (props) => {
    const { authenticated, role, currentUser, location, onLogout } = props;

    const [imageFile, setImageFile] = useState(null);
    const [zalo, setZalo] = useState(currentUser?.zaloUrl);
    const [facebook, setFacebook] = useState(currentUser?.facebookUrl);

    const handleZaloChange = (event) => {
        setZalo(event.target.value);
    };

    const handleFacebookChange = (event) => {
        setFacebook(event.target.value);
    };



    const handleSubmit = (event) => {
        const form = event.currentTarget;

        // Prepare data for updating the user profile
        const formData = new FormData();
        if (imageFile) formData.append('file', imageFile);
        formData.append('zalo', zalo);
        formData.append('facebook', facebook)

        event.preventDefault();
        // Handle form submission

        AuthService.uploadProfile(formData).then(response => {
            setImageFile(null);
            form.elements.file.value = "";
            toast.success("Cập nhật thông tin cá nhân thành công.");
            props.loadCurrentUser();
        }).catch(error => {
            toast.error(error.response?.data?.message || error.message || 'Oops! Có điều gì đó xảy ra. Vui lòng thử lại!');
        }
        )


    };

    if (!authenticated) {
        return <Navigate
            to={{
                pathname: "/login-rentaler",
                state: { from: location }
            }} />;
    }


    return (
        <div className="wrapper">
            <nav id="sidebar" className="sidebar js-sidebar">
                <div className="sidebar-content js-simplebar">
                    <a className="sidebar-brand" href="index.html">
                        <span className="align-middle">RENTALER PRO</span>
                    </a>
                    <SidebarNav />
                </div>
            </nav>

            <div className="main">
                <Nav onLogout={onLogout} currentUser={currentUser} />

                <main style={{ margin: "20px 20px 20px 20px" }}>
                    <div className="profile-info">
                        <div className="profile-avatar">
                            {
                                currentUser && currentUser.imageUrl ? (
                                    <img src={currentUser.imageUrl} alt={currentUser.name} />
                                ) : (
                                    <div className="text-avatar">
                                        <span>{currentUser && currentUser.name && currentUser.name[0]}</span>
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
                                    <input type="text" className="form-control" name='address' value={currentUser && currentUser.address} id="inputAddress" placeholder="Peter Parker" disabled />
                                </div>
                                <div class="mb-3">
                                    <label class="form-label">Tải Hình Ảnh</label>
                                    <ImageInput onSelect={files => setImageFile(files[0])} />
                                </div>
                                <div class="mb-3">
                                    <label class="form-label" for="inputAddress">Liện hệ Zalo </label>
                                    <input type="text" className="form-control" name='zalo'
                                        value={zalo}
                                        onChange={handleZaloChange}
                                        id="inputAddress" placeholder="https://zalo.me/(Số điện thoại)" />
                                </div>
                                <div class="mb-3">
                                    <label class="form-label" for="inputAddress">Liên Hệ Facebook</label>
                                    <input type="text" className="form-control" name='facebook'
                                        value={facebook}
                                        onChange={handleFacebookChange}
                                        id="inputAddress" placeholder="https://www.facebook.com/(Domain trang cá nhân)" />
                                </div>
                                <button type="submit" class="btn btn-primary">Submit</button>
                            </form>
                        </div>
                    </div>
                </main>
            </div>
        </div>
    )
}



export default ProfileRentaler;