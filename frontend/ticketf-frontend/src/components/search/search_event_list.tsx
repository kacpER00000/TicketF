import {EventSummary} from "@/types/types";
import {format} from "date-fns";
import Image from "next/image";

type SearchEventListProps = {
    events: EventSummary[];
    loadMore: () => void;
}

const SearchEventList = ({events, loadMore}: SearchEventListProps) => {
    return(
        <div className="flex flex-col gap-3">
            {events.map((event) =>
                <div key={event.eventId}  className="flex flex-1 gap-3 p-3 hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer">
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
                    <div className={`flex flex-1 flex-col p-3 rounded-lg border bg-white transition duration-200 cursor-pointer overflow-hidden`}>
                        <p className="font-light">{format(new Date(event.startDate), 'MM-dd-yyyy')} &bull; {format(new Date(event.startDate), 'kk:mm')}</p>
                        <p className="font-semibold">{event.name}</p>
                        <p className="font-light">{event.locationSummary.city.cityName} - {event.locationSummary.name}</p>
                    </div>
                </div>
            )}
        </div>
    );
}

export default SearchEventList