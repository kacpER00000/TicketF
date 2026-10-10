"use client"

import {SearchProposed} from "@/types/types";
import {format} from "date-fns";
import Image from "next/image";
import Link from "next/link";
import {Button} from "@/components/ui/button";

type ProposedSearchListProps = {
    proposedSearch: SearchProposed;
    query: string;
    from: Date | undefined;
    to: Date | undefined;
}

const ProposedSearchList = ({proposedSearch, query, from, to}: ProposedSearchListProps) => {
    const searchParams = new URLSearchParams();
    searchParams.append("q", query);
    if(from){
        searchParams.append("from",from.toISOString());
    }
    if(to){
        searchParams.append("to", to.toISOString());
    }
    return(
        <div className="flex flex-col p-8 gap-3 bg-white justify-center rounded-lg shadow-sm">
            <h1 className="text-lg font-semibold tracking-tight">Events ({proposedSearch.events.length}):</h1>
            {proposedSearch.events.map(event =>
                <div className="flex flex-1 gap-3 p-3 hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer" key={event.eventId}>
                    {event.imgUrl &&
                        <div className="relative h-14 w-26 shrink-0 overflow-hidden rounded-md">
                            <Image
                                src={event.imgUrl}
                                alt={event.name}
                                fill

                                className="object-cover"
                            />
                        </div>
                    }
                    <div className="flex flex-col gap-1">
                        <p className="text-base font-semibold tracking-tight">{event.name}</p>
                        <p className="text-md font-light">{format(event.startDate,'dd-MM-yyyy')} - {format(event.endDate,'dd-MM-yyyy')} | {event.locationSummary.name}, {event.locationSummary.city.cityName}</p>
                    </div>
                </div>
            )}
            {proposedSearch.events.length > 0 && <Link href={"/search?" + searchParams.toString() + "&tab=events"}>
                <Button className="p-3 bg-red-600 text-white w-fit hover:bg-red-700 transition duration-200">Show
                    all
                </Button>
            </Link>
            }
            <hr/>
            <h1 className="text-lg font-semibold tracking-tight">Artists: ({proposedSearch.artists.length}):</h1>
            {proposedSearch.artists.map(artist =>
                <Link href={'/artists/' + artist.artistId} className="flex flex-1 items-center gap-3 p-3 hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer" key={artist.artistId}>
                    {artist.imgUrl &&
                        <div className="relative rounded-full h-14 w-14 shrink-0 overflow-hidden">
                            <Image
                                src={artist.imgUrl}
                                alt={artist.lastName}
                                fill

                                className="object-cover"
                            />
                        </div>
                    }
                    <p className="text-base font-semibold tracking-tight">{artist.firstName} {artist.lastName}</p>
                </Link>
            )}
            {proposedSearch.artists.length > 0 && <Link href={"/search?" + searchParams.toString() + "&tab=artists"}>
                <Button className="p-3 bg-red-600 text-white w-fit hover:bg-red-700 transition duration-200">Show
                    all</Button>
            </Link>
            }
            <hr/>
            <h1 className="text-lg font-semibold tracking-tight">Venues: ({proposedSearch.locations.length}):</h1>
            {proposedSearch.locations.map(location =>
                <Link href={'/locations/' + location.locationId} className="flex flex-1 items-center gap-3 p-3 hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer" key={location.locationId}>
                    {location.imgUrl &&
                        <div className="relative rounded-md h-14 w-26 shrink-0 overflow-hidden">
                            <Image
                                src={location.imgUrl}
                                alt={location.name}
                                fill

                                className="object-cover"
                            />
                        </div>
                    }
                    <div className="flex flex-col gap-1">
                        <p className="text-base font-semibold tracking-tight">{location.name}</p>
                        <p className="text-md font-light">{location.street}, {location.city.cityName}</p>
                    </div>
                </Link>
            )}
            {proposedSearch.locations.length > 0 && <Link href={"/search?" + searchParams.toString() + "&tab=locations"}>
                <Button className="p-3 bg-red-600 text-white w-fit hover:bg-red-700 transition duration-200">Show
                    all</Button>
            </Link>
            }
        </div>
    );
}

export default ProposedSearchList;