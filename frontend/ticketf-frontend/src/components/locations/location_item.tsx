import {LocationSummary} from "@/types/types";
import Image from "next/image";

type LocationItemProps = {
    location: LocationSummary
}

const LocationItem = ({location}: LocationItemProps) => {
    return(
        <div className="w-full max-w-lg max-h-full rounded-lg bg-card shadow-sm border hover:bg-red-300 transition duration-200 cursor-pointer overflow-hidden">
            {location.imgUrl &&
                <div className="relative w-full aspect-video">
                    <Image
                        src={location.imgUrl}
                        alt={location.name}
                        fill
                        sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
                        className="absolute object-cover"
                    />
                </div>
            }
            <div className="p-3">
                <h3 className="text-lg font-semibold tracking-tight">{location.name}</h3>
                <p>{location.street}, {location.city.cityName}</p>
            </div>
        </div>
    );
}
export default LocationItem;