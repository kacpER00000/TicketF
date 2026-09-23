import {EventApi} from "@/lib/events";
import EventCard from "./EventCard";

const EventList = async () => {
    const events = await EventApi.getLatestEvents();
    return(
        <article className="flex flex-1 flex-col gap-3">
            <h1 className="text-white text-2xl font-semibold">Upcoming Events</h1>
            <div className="flex flex-1 gap-3 overflow-x-auto">
                {events.map((event) => (
                    <EventCard key={event.eventId} event={event} />
                ))}
            </div>
        </article>
    );
}

export default EventList;