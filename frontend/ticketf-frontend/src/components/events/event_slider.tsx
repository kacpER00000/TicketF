import Card from "@/components/layout/card";
import {EventItem, EventSummary} from "@/types/types";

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
                    <Card
                        key={event.eventId}
                        id={event.eventId}
                        name={event.name}
                        imgUrl={event.imgUrl}
                    />
                ))}
            </div>
        </article>
    );
}

export default EventSlider;