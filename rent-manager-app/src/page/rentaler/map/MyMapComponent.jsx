import React from "react";
import { GoogleMap, MarkerF, useJsApiLoader } from "@react-google-maps/api";

const key = import.meta.env.REACT_APP_GOOGLE_MAPS_KEY;
const libraries = ["places"];

function RoomMap({ center }) {
  const { isLoaded, loadError } = useJsApiLoader({ googleMapsApiKey: key, libraries });
  if (loadError) return null;
  if (!isLoaded) return <p>Đang tải bản đồ…</p>;
  return (
    <GoogleMap zoom={15} center={center} mapContainerStyle={{ height: "400px" }}>
      <MarkerF position={center} />
    </GoogleMap>
  );
}

export default function Map({ latitude, longitude }) {
  if (!latitude && !longitude) return null;
  if (!key) {
    return <a href={`https://www.google.com/maps/search/?api=1&query=${latitude},${longitude}`}
        target="_blank" rel="noopener noreferrer">Xem trên Google Maps</a>;
  }
  return <RoomMap center={{ lat: Number(latitude), lng: Number(longitude) }} />;
}
