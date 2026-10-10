"use client"
import {format} from "date-fns";
import Image from "next/image";
import {useInfiniteQuery} from "@tanstack/react-query";
import {SearchAPI} from "@/lib/search";
import {useOnInView} from "react-intersection-observer";
import SearchLoading from "@/components/search/search_loading";

type SearchEventListProps = {
    query: string;
    from: Date | undefined;
    to: Date | undefined;
}

const SearchEventList = ({query, from, to}: SearchEventListProps) => {
    const {
        data: pageData,
        isLoading,
        isError,
        fetchNextPage,
        hasNextPage,
        isFetchingNextPage,
    } = useInfiniteQuery({
        queryKey: ["searchEvents", query, from, to],
        queryFn: ({ pageParam = 0 }) => SearchAPI.searchEvents(query, pageParam, from, to),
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
            {pageData?.pages.map((page) =>
                <>
                    {page?.content.map((event) =>
                        <div key={event.eventId} className="flex flex-1 gap-3 p-3 items-center hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer">
                            {event.imgUrl &&
                                <div className="relative h-26 w-52 shrink-0 overflow-hidden rounded-md">
                                    <Image
                                        src={event.imgUrl}
                                        alt={event.name}
                                        fill
                                        className="object-cover"
                                    />
                                </div>
                            }
                            <div className={`flex flex-1 flex-col p-3 rounded-lg transition duration-200 cursor-pointer overflow-hidden`}>
                                <p className="font-light">{format(new Date(event.startDate), 'MM-dd-yyyy')} &bull; {format(new Date(event.startDate), 'kk:mm')}</p>
                                <p className="font-semibold text-lg">{event.name}</p>
                                <p className="font-light">{event.locationSummary.city.cityName} - {event.locationSummary.name}</p>
                            </div>
                        </div>
                    )}
                    {isFetchingNextPage && <SearchLoading shape='rect'/>}
                </>
            )}
            <div ref={trackingRef}></div>
        </div>
    );
}

export default SearchEventList