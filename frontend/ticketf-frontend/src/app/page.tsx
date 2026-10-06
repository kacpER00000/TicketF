import TrendingArtistList from "@/components/artists/TrendingArtistList";
import TrendingCitiesList from "@/components/cities/TrendingCitiesList";
import {EventApi} from "@/lib/events";
import EventSlider from "@/components/events/event_slider";
const Home = async () => {
    const [upcomingEvents, trendingEvents] = await Promise.all([
        await EventApi.getLatestEvents(),
        await EventApi.getTrendingEvents()
    ])


  return (
    <div className="flex flex-col flex-1 p-10 font-sans bg-black">
      <main>
          <EventSlider title="Upcoming events" events={upcomingEvents} />
          <EventSlider title="Trending events" events={trendingEvents} />
          <TrendingArtistList />
          <TrendingCitiesList />
      </main>
    </div>
  );
}

export default Home;