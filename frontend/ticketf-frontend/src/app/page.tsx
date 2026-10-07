import ArtistSlider from "@/components/artists/artist_slider";
import TrendingCitiesList from "@/components/cities/TrendingCitiesList";
import {EventApi} from "@/lib/events";
import EventSlider from "@/components/events/event_slider";
import {Artist} from "@/types/types";
import Link from "next/link";
import Card from "@/components/layout/card";
import {ArtistApi} from "@/lib/artists";
const Home = async () => {
    const [upcomingEvents, trendingEvents, trendingArtists] = await Promise.all([
        await EventApi.getLatestEvents(),
        await EventApi.getTrendingEvents(),
        await ArtistApi.getTrendingArtists()
    ])


  return (
    <div className="flex flex-col flex-1 p-10 font-sans bg-black">
      <main>
          <EventSlider title="Upcoming events" events={upcomingEvents} />
          <EventSlider title="Trending events" events={trendingEvents} />
          <article className="flex flex-1 flex-col gap-3 pb-3">
              <h1 className="text-white text-2xl font-semibold">Trending artists</h1>
              <ArtistSlider
                artists={trendingArtists}
              />
          </article>
          <TrendingCitiesList />
      </main>
    </div>
  );
}

export default Home;