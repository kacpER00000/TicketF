import {notFound} from "next/navigation";
import {CityApi} from "@/lib/cities";
import Image from "next/image";
import {format } from "date-fns";
import EventList from "@/components/events/event_list";
import LocationList from "@/components/locations/location_list";

type CityPageProps = {
    cityId: string;
}

const CityPage = async ({cityId}: CityPageProps) => {
    const city = await CityApi.getCity(cityId);
    if(!city){
        notFound()
    }
    return(
        <article>
            <div className="relative w-full h-[60vh] min-h-[400px]">
                {city.imgUrl &&
                    <Image
                        src={city.imgUrl}
                        alt={city.cityName}
                        fill
                        priority
                        className="object-cover"
                    />
                }
                <div className="absolute inset-0 bg-linear-to-t from-black via-black/40 to-transparent" />
                <div className="absolute inset-0 flex flex-col gap-3 justify-center px-8 text-white">
                    <h1 className="text-6xl md:text-8xl font-black uppercase tracking-tight">
                        {city.cityName}
                    </h1>
                    <p>
                        {city.description}
                    </p>
                </div>
            </div>
            <div className="flex flex-col gap-3 justify-center px-8 pb-8">
                {city.trendingEvents.length > 0 &&
                    <>
                        <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Trending events in {city.cityName}</h2>
                        <EventList
                            events={city.trendingEvents}
                        />
                    </>
                }
            </div>
            <div className="flex flex-col gap-3 justify-center p-8 bg-red-600">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Venues in {city.cityName}</h2>
                <LocationList
                    locations={city.locations}
                />
            </div>
            <div className="flex flex-col gap-3 justify-center p-8">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">All events in {city.cityName}</h2>
                <div className="flex flex-col gap-3">
                    {city.allEvents.map((event) =>
                        <div key={event.eventId} className="flex flex-1 flex-col p-3 rounded-lg border bg-white hover:bg-red-300 transition duration-200 cursor-pointer overflow-hidden">
                            <p className="font-light">{format(new Date(event.startDate), 'MM-dd-yyyy')} &bull; {format(new Date(event.startDate), 'kk:mm')}</p>
                            <p className="font-semibold">{event.name}</p>
                            <p className="font-light">{event.locationSummary.city.cityName} - {event.locationSummary.name}</p>
                        </div>
                    )}
                </div>
            </div>
        </article>
    )
}

export default CityPage;