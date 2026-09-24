import {ArtistApi} from "@/lib/artists";
import {notFound} from "next/navigation";
import { differenceInYears } from "date-fns";
import Image from "next/image";
import Card from "@/components/layout/card";
type ArtistPageProps = {
    artistId: string;
}

const ArtistPage = async ({artistId}: ArtistPageProps) => {
    const artist = await ArtistApi.getArtistById(artistId);
    if(!artist){
        notFound()
    }
    return (
        <article>
            <h1 className="text-5xl font-bold mb-10 text-white">{artist.firstName + " " + artist.lastName}</h1>
            <div className="flex flex-1 gap-10 text-white">
                {artist.imgUrl &&
                    <div className="relative flex aspect-square bg-red-300 rounded-full w-1/6 h-1/6 overflow-hidden">
                        <Image
                            src={artist.imgUrl}
                            alt={artist.firstName}
                            fill
                            className="object-cover"
                        />
                    </div>
                }
                <div className="flex w-full h-full items-center">
                    <div className="flex flex-col gap-10">
                        <div>
                            <h2 className="text-3xl font-bold mb-3">Details</h2>
                            <p>Age: {differenceInYears(new Date(), new Date(artist.birthDate))} years</p>
                            <p>Date of birth: {artist.birthDate}</p>
                            <p>Birthplace: {artist.birthplace}</p>
                        </div>
                        <div>
                            <h2 className="text-3xl font-bold mb-3">Description</h2>
                            <p>{artist.description}</p>
                        </div>
                        <div>
                            <h2 className="text-3xl font-bold mb-3">Events</h2>
                            <div className="flex flex-1 gap-3 overflow-x-auto text-black overflow-y-auto">
                                {artist.events.length > 0 ?
                                    artist.events.map((event) => (
                                        <Card
                                            key={event.eventId}
                                            id={event.eventId}
                                            name={event.name}
                                            imgUrl={event.imgUrl}
                                        />
                                    ))
                                    :
                                    <p className="text-white">{artist.firstName + " " + artist.lastName} is not currently participating in any event.</p>
                                }
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </article>
    )
}
export default ArtistPage;