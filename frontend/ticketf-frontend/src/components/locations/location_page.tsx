import Image from "next/image";
import EventList from "@/components/events/event_list";
import {LocationAPI} from "@/lib/locations";
import {notFound} from "next/navigation";
import {EventApi} from "@/lib/events";
import ArtistSlider from "@/components/artists/artist_slider";

type LocationPageProps = {
    locationId: string
}

const LocationPage = async ({locationId}: LocationPageProps) => {
    const location = await LocationAPI.getLocationById(locationId);
    if (!location) {
        notFound();
    }
    const eventsInitialPageable = await EventApi.getEventsByLocationId(locationId);
    return(
        <>
            <div className="relative w-full h-[60vh] min-h-[400px]">
                {location.imgUrl &&
                    <Image
                        src={location.imgUrl}
                        alt={location.name}
                        fill
                        priority
                        className="object-cover"
                    />
                }
                <div className="absolute inset-0 bg-linear-to-t from-black via-black/40 to-transparent" />
                <div className="absolute inset-0 flex flex-col gap-3 justify-center px-8 text-white">
                    <h1 className="text-6xl md:text-8xl font-black uppercase tracking-tight">
                        {location.name}
                    </h1>
                    <p className="tracking-tight font-semibold text-lg">
                        {location.street}, {location.city.cityName}
                    </p>

                </div>
            </div>
            <div className="flex flex-col gap-3 p-8 justify-center">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Description</h2>
                <p className="tracking-tight font-semibold text-lg text-white">
                    {location.description}
                </p>
            </div>
            {eventsInitialPageable && eventsInitialPageable?.content.length > 0 &&
                <div className="flex flex-col gap-3 justify-center p-8 bg-red-600">
                    <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">All events in {location.name}</h2>
                    <EventList
                        eventsPageable={eventsInitialPageable}
                        entityId={location.locationId}
                        entityType='location'
                        color='red'
                    />
                </div>
            }
            {location.artistsPerformed.length > 0 &&
                <div className="flex flex-col gap-3 justify-center p-8">
                    <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Artists that performed in {location.name}</h2>
                    <ArtistSlider
                        artists={location.artistsPerformed}
                    />
                </div>
            }
        </>
    );
}

export default LocationPage;