"use client"
import {usePathname, useSearchParams, useRouter} from "next/navigation";
import {Tabs, TabsContent, TabsList, TabsTrigger} from "@/components/ui/tabs";
import SearchEventList from "@/components/search/search_event_list";
import SearchArtistList from "@/components/search/search_artist_list";
import SearchLocationsList from "@/components/search/search_locations_list";

const SearchList = () => {
    const searchParams = useSearchParams();
    const router = useRouter();
    const pathname = usePathname();
    const currentTab = searchParams.get("tab") || "events";
    const query = searchParams.get("q") || "";
    const fromDateStr = searchParams.get("from") || undefined;
    const toDateStr = searchParams.get("to") || undefined;

    const fromDate = fromDateStr ? new Date(fromDateStr) : undefined;
    const toDate = toDateStr ? new Date(toDateStr) : undefined;

    const changeTab = (tab: string) => {
        const params = new URLSearchParams(searchParams.toString());
        params.set("tab",tab);
        router.replace(`${pathname}?${params.toString()}`,{ scroll: false });
    }

    return(
        <div className="flex flex-1 w-full">
            <Tabs defaultValue={currentTab} onValueChange={changeTab} className="w-full">
                <div className="w-full flex justify-center m-3">
                    <TabsList variant="line">
                        <TabsTrigger value="events">Events</TabsTrigger>
                        <TabsTrigger value="artists">Artists</TabsTrigger>
                        <TabsTrigger value="locations">Locations</TabsTrigger>
                    </TabsList>
                </div>
                <TabsContent value={"events"}>
                    <SearchEventList
                        query={query}
                        from={fromDate}
                        to={toDate}
                    />
                </TabsContent>
                <TabsContent value={"artists"}>
                    <SearchArtistList query={query} />
                </TabsContent>
                <TabsContent value={"locations"}>
                    <SearchLocationsList query={query} />
                </TabsContent>
            </Tabs>
        </div>
    );

}

export default SearchList;