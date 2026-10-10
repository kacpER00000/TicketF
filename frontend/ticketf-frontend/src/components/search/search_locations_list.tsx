"use client"
import Image from "next/image";
import Link from "next/link";
import {useInfiniteQuery} from "@tanstack/react-query";
import {SearchAPI} from "@/lib/search";
import {useOnInView} from "react-intersection-observer";
import SearchLoading from "@/components/search/search_loading";

type SearchLocationsListProps = {
    query: string;
}

const SearchLocationsList = ({query}: SearchLocationsListProps) => {
    const {
        data: pageData,
        isLoading,
        isError,
        fetchNextPage,
        hasNextPage,
        isFetchingNextPage,
    } = useInfiniteQuery({
        queryKey: ["searchLocations", query],
        queryFn: ({ pageParam = 0 }) => SearchAPI.searchLocations(query, pageParam),
        initialPageParam: 0,
        getNextPageParam: (lastPage) => {
            if(!lastPage || lastPage.last){
                return undefined;
            }
            return lastPage.number + 1;
        },
        enabled: !!query,
    });

    const trackingRef = useOnInView(
        (inView) => {
            if(inView && hasNextPage) {
                fetchNextPage();
            }
        }
    )

    if (isLoading) {
        return <div className="p-4 text-sm">Loading ...</div>;
    }
    if(isError) {
        return <div className="p-4 text-sm">Search error...</div>;
    }
    if(pageData?.pages.length === 0) {
        return <div className="p-4 text-sm">No data.</div>;
    }
    return(
        <div className="flex flex-col gap-3">
            {pageData?.pages.map((page, index) =>
                <div key={index} className="flex flex-col gap-3">
                    {page?.content.map((location) =>
                        <Link
                            key={location.locationId}
                            href={`/locations/${location.locationId}`}
                            className="flex flex-1 gap-3 p-3 items-center hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer"
                        >
                            {location.imgUrl &&
                                <div className="relative h-26 w-52 shrink-0 overflow-hidden rounded-md">
                                    <Image
                                        src={location.imgUrl}
                                        alt={location.name}
                                        fill
                                        className="object-cover"
                                    />
                                </div>
                            }
                            <div className="flex flex-1 flex-col p-3 rounded-lg overflow-hidden">
                                <p className="font-semibold text-lg">{location.name}</p>
                                <p className="font-light">{location.city.cityName} - {location.street}</p>
                            </div>
                        </Link>
                    )}
                    {isFetchingNextPage && <SearchLoading shape='rect'/>}
                </div>
            )}
            <div ref={trackingRef}></div>
        </div>
    );
}

export default SearchLocationsList
