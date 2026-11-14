import Card from "@/components/layout/card";
import {EventItem, EventSummary} from "@/types/types";
import Link from "next/link";

type EventListProps = {
    title?: string;
    events: EventItem[] | EventSummary[];
}

const EventSlider = ({title, events}: EventListProps) => {
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            {title && <h1 className="text-white text-2xl font-semibold">{title}</h1>}
            <div className="flex flex-1 gap-3 overflow-x-auto">
                {events.map((event) => (
                    <Link key={event.eventId} href={`/events/${event.eventId}`}>
                        <Card
                            id={event.eventId}
                            name={event.name}
                            imgUrl={event.imgUrl}
                        />
                    </Link>
                ))}
            </div>
        </article>
    );
}

export default EventSlider;