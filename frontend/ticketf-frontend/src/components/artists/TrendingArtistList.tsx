import Card from "@/components/layout/card";
import {ArtistApi} from "@/lib/artists";
import {Artist} from "@/types/types";
import Link from "next/link";

const TrendingArtistList = async () => {
    const artists = await ArtistApi.getTrendingArtists();
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            <h1 className="text-white text-2xl font-semibold">Trending artists</h1>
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
        </article>
    );
}
export default TrendingArtistList;