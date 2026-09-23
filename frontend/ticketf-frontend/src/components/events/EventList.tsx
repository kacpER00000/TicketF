import {EventApi} from "@/lib/events";
import Card from "@/components/layout/card";

const EventList = async () => {
    const events = await EventApi.getLatestEvents();
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            <h1 className="text-white text-2xl font-semibold">Upcoming Events</h1>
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

export default EventList;