"use client"

import {format} from "date-fns";
import {EventSummaryPageable} from "@/types/types";
import {useState} from "react";
import {Button} from "@/components/ui/button";
import {Spinner} from "@/components/ui/spinner";
import {EventApi} from "@/lib/events";

type EventListProps = {
    eventsPageable: EventSummaryPageable;
    entityId: string | number;
    entityType: 'city' | 'location';
    color: 'black' | 'red';
}

const EventList = ({eventsPageable, entityId, entityType, color}: EventListProps) => {
    const [pageData, setPageData] = useState(eventsPageable);
    const [isLoading, setIsLoading] = useState(false);

    const fetchMoreEvents = async () => {
        if(pageData.last || isLoading){return;}
        setIsLoading(true);
        try{
            const nextPageData = entityType === 'city' ?
                await EventApi.getEventsByCityId(entityId, pageData.number + 1)
                :
                await EventApi.getEventsByLocationId(entityId, pageData.number + 1);
            if(nextPageData === null){return;}
            setPageData((prev) => ({
                ...nextPageData,
                content: [...prev.content, ...nextPageData.content]
            }));
        } catch(error){
            console.error(error);
        } finally {
            setIsLoading(false);
        }
    }

    return(
        <>
            <div className="flex flex-col gap-3">
                {pageData.content.map((event) =>
                    <div key={event.eventId} className={`flex flex-1 flex-col p-3 rounded-lg border ${color === 'black' ? 'hover:bg-red-300' : 'hover:bg-gray-400'} bg-white transition duration-200 cursor-pointer overflow-hidden`}>
                        <p className="font-light">{format(new Date(event.startDate), 'MM-dd-yyyy')} &bull; {format(new Date(event.startDate), 'kk:mm')}</p>
                        <p className="font-semibold">{event.name}</p>
                        <p className="font-light">{event.locationSummary.city.cityName} - {event.locationSummary.name}</p>
                    </div>
                )}
            </div>
            {!pageData.last &&
                <Button className={`flex max-w-fit gap-1 ${color === 'black' ? 'bg-red-600 hover:bg-red-700' : 'bg-black'} transition-colors justify-center items-center`} onClick={fetchMoreEvents} disabled={isLoading}>
                    <span className="text-lg font-semibold p-1">Show more</span>
                    {isLoading &&
                        <Spinner data-icon="inline-start"/>
                    }
                </Button>
            }
        </>
    );
}
export default EventList;