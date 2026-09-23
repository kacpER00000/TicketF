import Card from "@/components/layout/card";
import {ArtistApi} from "@/lib/artists";
import {Artist} from "@/types/types";

const TrendingArtistList = async () => {
    const artists = await ArtistApi.getTrendingArtists();
    return(
        <article className="flex flex-1 flex-col gap-3 pb-3">
            <h1 className="text-white text-2xl font-semibold">Trending artists</h1>
            <div className="flex flex-1 gap-3 overflow-x-auto">
                {artists.map((artist: Artist) => (
                    <Card
                        key={artist.artistId}
                        id={artist.artistId}
                        name={artist.firstName + " " + artist.lastName}
                        imgUrl={artist.imgUrl}
                    />
                ))}
            </div>
        </article>
    );
}
export default TrendingArtistList;