import React, { useState } from "react";
import { Autocomplete, useJsApiLoader } from "@react-google-maps/api";

const key = import.meta.env.REACT_APP_GOOGLE_MAPS_KEY;
const libraries = ["places"];

function AddressInput({ latLong, address }) {
  return <input id="address" className="form-control" required value={address || ""}
    placeholder="Địa chỉ phòng" onChange={event => latLong(0, 0, event.target.value)} />;
}

function PlacesInput(props) {
  const { isLoaded, loadError } = useJsApiLoader({ googleMapsApiKey: key, libraries });
  const [search, setSearch] = useState(null);
  if (!isLoaded || loadError) return <AddressInput {...props} />;
  function selectPlace() {
    const place = search?.getPlace();
    const location = place?.geometry?.location;
    if (location) props.latLong(location.lat(), location.lng(), place.formatted_address || place.name);
  }
  return (
    <Autocomplete onLoad={setSearch} onPlaceChanged={selectPlace}>
      <AddressInput {...props} />
    </Autocomplete>
  );
}

export default function AddressSearch(props) {
  return key ? <PlacesInput {...props} /> : <AddressInput {...props} />;
}
