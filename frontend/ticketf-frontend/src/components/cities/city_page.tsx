import {notFound} from "next/navigation";
import {CityApi} from "@/lib/cities";
import Image from "next/image";
import EventSlider from "@/components/events/event_slider";
import LocationList from "@/components/locations/location_list";
import EventList from "@/components/events/event_list";
import {EventApi} from "@/lib/events";

type CityPageProps = {
    cityId: string;
}

const CityPage = async ({cityId}: CityPageProps) => {
    const city = await CityApi.getCity(cityId);
    if(!city){
        notFound()
    }
    const eventsInitialPageable = await EventApi.getEventsByCityId(city?.cityId);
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
                        <EventSlider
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
            {eventsInitialPageable && eventsInitialPageable?.content.length > 0 &&
                <div className="flex flex-col gap-3 justify-center p-8">
                    <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">All events in {city.cityName}</h2>
                    <EventList
                        eventsPageable={eventsInitialPageable}
                        entityId={city.cityId}
                        entityType='city'
                        color='black'
                    />
                </div>
            }
        </article>
    )
}

export default CityPage;