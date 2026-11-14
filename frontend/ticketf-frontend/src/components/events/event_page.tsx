import {EventApi} from "@/lib/events";
import {notFound} from "next/navigation";
import {format} from "date-fns";
import {CalendarDays, MapPin} from "lucide-react";
import {cookies} from "next/headers";
import Link from "next/link";
import ArtistSlider from "@/components/artists/artist_slider";
import Card from "@/components/layout/card";
import Image from "next/image";

type EventProps = {
    eventId: string;
}

const EventPage = async ({eventId}: EventProps) => {
    const eventItem = await EventApi.getEventByEventId(eventId);

    if(!eventItem) {
        notFound()
    }

    const cookieStore= cookies();
    const isLogged = (await cookieStore).get("access-token")?.value !== undefined;

    return(
        <article>
            <div className="grid grid-cols-2">
                <div className="flex flex-col gap-3 justify-center p-8 text-white">
                    <h1 className="text-5xl md:text-6xl font-black uppercase tracking-tight">
                        {eventItem.name}
                    </h1>
                    <div className="flex flex-wrap items-center gap-6">
                        <div className="flex items-center gap-2">
                            <CalendarDays className="size-5 shrink-0" />
                            <p>
                                {format(new Date(eventItem.startDate), "dd/MM/yyyy")}{ eventItem.startDate === eventItem.endDate ? ` - ${format(new Date(eventItem.endDate), "dd/MM/yyyy")}` : '' }
                            </p>
                        </div>
                        <div className="flex items-center gap-2">
                            <MapPin className="size-5 shrink-0" />
                            <p>{eventItem.locationSummary.city.cityName}</p>
                        </div>
                    </div>
                    <p className="font-light text-white/80">
                        Organizer: <span className="font-medium text-white">{eventItem.organizerSummary.shortName}</span>
                    </p>
                </div>
                {eventItem.imgUrl &&
                    <div className="relative w-full aspect-video">
                        <Image
                            src={eventItem.imgUrl}
                            alt={eventItem.name}
                            fill
                            sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
                            className="absolute object-cover"
                        />
                    </div>
                }
            </div>
            <div className="flex flex-col gap-3 justify-center p-8 bg-red-600">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Tickets</h2>
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-6 rounded-lg border bg-white p-4 shadow-sm">
                    <div className="flex items-center gap-6">
                        <div className="flex flex-col items-center justify-center gap-0.5 border-r pr-6 font-light text-sm">
                            <p>{format(new Date(eventItem.startDate), "dd/MM/yyyy")}</p>
                            <p>{format(new Date(eventItem.startDate), "HH:mm")}</p>
                        </div>
                        <div className="flex flex-col gap-0.5">
                            <p className="text-sm font-light">{eventItem.organizerSummary.shortName}</p>
                            <p className="font-semibold text-lg leading-snug">{eventItem.name}</p>
                            <p className="text-sm font-light">{eventItem.locationSummary.city.cityName}, {eventItem.locationSummary.name}</p>
                        </div>
                    </div>
                    <div className="flex text-center px-4 py-2 justify-center items-center bg-red-600 text-white font-semibold rounded-lg cursor-pointer hover:bg-red-700 transition-colors duration-200 shrink-0">
                        { isLogged ?
                            <p>Buy tickets</p>
                            :
                            <Link href='/auth/login'>
                                <p>Login to buy tickets</p>
                            </Link>
                        }
                    </div>
                </div>
            </div>
            <div className="flex flex-col gap-3 justify-center p-8 text-white">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">About event</h2>
                <p className="leading-relaxed">{eventItem.description}</p>
            </div>
            <div className="flex flex-col gap-3 justify-center p-8 bg-red-600">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Artists</h2>
                <ArtistSlider artists={eventItem.artists}/>
            </div>
            <div className="flex flex-col gap-3 justify-center p-8">
                <h2 className="text-2xl md:text-3xl font-black uppercase tracking-tight text-white">Venue</h2>
                <div className="flex">
                    <Card
                        id={eventItem.locationSummary.locationId}
                        imgUrl={eventItem.locationSummary.imgUrl}
                        name={eventItem.locationSummary.name}
                    />
                </div>
            </div>
        </article>
    )
}

export default EventPage;