"use client"
import {useSearchParams} from "next/navigation";
import {Tabs, TabsList, TabsTrigger} from "@/components/ui/tabs";

const SearchList = () => {
    const searchParams = useSearchParams();
    const currentTab = searchParams.get("tab") || "events";
    const query = searchParams.get("q");

    console.log(currentTab);
    console.log(query);

    return(
        <div>
            <Tabs defaultValue={currentTab}>
                <TabsList variant="line">
                    <TabsTrigger value="events">Events</TabsTrigger>
                    <TabsTrigger value="artists">Artists</TabsTrigger>
                    <TabsTrigger value="locations">Locations</TabsTrigger>
                </TabsList>
            </Tabs>
        </div>
    );

}

export default SearchList;