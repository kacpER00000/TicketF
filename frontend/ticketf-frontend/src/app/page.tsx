import EventList from "@/components/events/EventList";
export default function Home() {
  return (
    <div className="flex flex-col flex-1 p-10 font-sans bg-black">
      <main>
          <EventList />
      </main>
    </div>
  );
}
