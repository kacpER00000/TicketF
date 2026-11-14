import {Suspense} from "react";
import EventPage from "@/components/events/event_page";

const Page = ({params}: PageProps<'/events/[eventId]'>) => {
    return(
        <section className="flex flex-col flex-1 font-sans bg-black">
            <Suspense fallback={<div>Loading...</div>}>
                {
                    params.then(
                        ({eventId}) => <EventPage eventId={eventId} />
                    )
                }
            </Suspense>
        </section>
    )
}

export default Page;