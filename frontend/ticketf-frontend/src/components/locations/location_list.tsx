import {LocationSummary} from "@/types/types";
import LocationItem from "@/components/locations/location_item";

type LocationListProps = {
    locations: LocationSummary[];
}

const LocationList = ({locations}: LocationListProps) => {
    return(
        <div className="flex flex-1 gap-3 overflow-x-auto">
            {locations.map((location) =>
                <LocationItem
                    key={location.locationId}
                    location={location}
                />
            )}
        </div>
    );
}

export default LocationList