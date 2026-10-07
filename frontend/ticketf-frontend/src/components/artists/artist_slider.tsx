import Card from "@/components/layout/card";
import {ArtistApi} from "@/lib/artists";
import {Artist} from "@/types/types";
import Link from "next/link";

type ArtistSliderProps = {
    artists: Artist[];
}

const ArtistSlider = async ({artists}: ArtistSliderProps) => {
    return(
        <div className="flex flex-1 gap-3 overflow-x-auto">
            {artists.map((artist: Artist) => (
                <Link key={artist.artistId} href={'/artists/' + artist.artistId} className="flex flex-col h-full w-full">
                    <Card
                        id={artist.artistId}
                        name={artist.firstName + " " + artist.lastName}
                        imgUrl={artist.imgUrl}
                    />
                </Link>
            ))}
        </div>
    );
}
export default ArtistSlider;