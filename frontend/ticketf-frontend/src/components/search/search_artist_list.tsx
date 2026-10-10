"use client"
import Image from "next/image";
import Link from "next/link";
import {useInfiniteQuery} from "@tanstack/react-query";
import {SearchAPI} from "@/lib/search";
import {useOnInView} from "react-intersection-observer";
import SearchLoading from "@/components/search/search_loading";

type SearchArtistListProps = {
    query: string;
}

const SearchArtistList = ({query}: SearchArtistListProps) => {
    const {
        data: pageData,
        isLoading,
        isError,
        fetchNextPage,
        hasNextPage,
        isFetchingNextPage,
    } = useInfiniteQuery({
        queryKey: ["searchArtists", query],
        queryFn: ({ pageParam = 0 }) => SearchAPI.searchArtists(query, pageParam),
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
                    {page?.content.map((artist) =>
                        <Link
                            key={artist.artistId}
                            href={`/artists/${artist.artistId}`}
                            className="flex flex-1 gap-3 p-3 items-center hover:bg-red-300 rounded-2xl transition duration-200 cursor-pointer"
                        >
                            {artist.imgUrl &&
                                <div className="relative h-26 w-26 shrink-0 overflow-hidden rounded-full">
                                    <Image
                                        src={artist.imgUrl}
                                        alt={`${artist.firstName} ${artist.lastName}`}
                                        fill
                                        className="object-cover"
                                    />
                                </div>
                            }
                            <div className="flex flex-1 flex-col p-3 rounded-lg overflow-hidden">
                                <p className="font-semibold text-lg">{artist.firstName} {artist.lastName}</p>
                                <p className="font-light">{artist.birthplace}</p>
                            </div>
                        </Link>
                    )}
                    {isFetchingNextPage && <SearchLoading shape='circle'/>}
                </div>
            )}
            <div ref={trackingRef}></div>
        </div>
    );
}

export default SearchArtistList
