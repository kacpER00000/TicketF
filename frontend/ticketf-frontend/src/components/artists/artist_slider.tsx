import Card from "@/components/layout/card";
import {Artist, ArtistSummary} from "@/types/types";
import Link from "next/link";

type ArtistSliderProps = {
    artists: Artist[] | ArtistSummary[];
}

const ArtistSlider = async ({artists}: ArtistSliderProps) => {
    return(
        <div className="flex flex-1 gap-3 overflow-x-auto">
            {artists.map((artist: Artist | ArtistSummary) => (
                <Link key={artist.artistId} href={'/artists/' + artist.artistId}>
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