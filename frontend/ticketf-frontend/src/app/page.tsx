import EventList from "@/components/events/EventList";
import TrendingArtistList from "@/components/artists/TrendingArtistList";
export default function Home() {
  return (
    <div className="flex flex-col flex-1 p-10 font-sans bg-black">
      <main>
          <EventList />
          <TrendingArtistList />
      </main>
    </div>
  );
}
