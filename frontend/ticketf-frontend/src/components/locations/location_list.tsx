import {LocationSummary} from "@/types/types";
import LocationItem from "@/components/locations/location_item";
import Link from "next/link";

type LocationListProps = {
    locations: LocationSummary[];
}

const LocationList = ({locations}: LocationListProps) => {
    return(
        <div className="flex flex-1 gap-3 overflow-x-auto">
            {locations.map((location) =>
                <Link key={location.locationId} href={'/locations/' + location.locationId}>
                    <LocationItem
                        location={location}
                    />
                </Link>
            )}
        </div>
    );
}

export default LocationList