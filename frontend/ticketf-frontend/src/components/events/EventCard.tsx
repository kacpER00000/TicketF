import {EventItem} from "@/types/types";
import Image from "next/image";

type EventCardProps = {
    event: EventItem
}

const EventCard = ({event}: EventCardProps) => {
    return(
        <div className="w-full max-w-lg rounded-lg bg-card shadow-sm border hover:bg-red-300 transition duration-200 cursor-pointer overflow-hidden">
            {event.imgUrl &&
                <div className="relative w-full aspect-video">
                    <Image
                        src={event.imgUrl}
                        alt={event.name}
                        fill
                        sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
                        className="absolute object-cover"
                    />
                </div>
            }
            <h3 className="p-3 text-lg font-semibold tracking-tight">{event.name}</h3>
        </div>
    );
}
export default EventCard;