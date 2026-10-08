import {ArtistSummaryPageable, EventSummaryPageable, LocationSummaryPageable, SearchProposed} from "@/types/types";

export const SearchAPI = {
    searchProposed: async (query: string): Promise<SearchProposed | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/proposed-search?query=${query}`,{
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json'
                },
                cache: 'no-cache',
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as SearchProposed;
            return data ?? null;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return null;
        }
    },

    searchEvents: async (query: string): Promise<EventSummaryPageable | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/events/search?query=${query}`,{
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json'
                },
                cache: 'no-cache',
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as EventSummaryPageable;
            return data ?? null;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return null;
        }
    },

    searchLocations: async (query: string): Promise<LocationSummaryPageable | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/locations/search?q=${query}`,{
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json'
                },
                cache: 'no-cache',
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as LocationSummaryPageable;
            return data ?? null;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return null;
        }
    },

    searchArtists: async (query: string): Promise<ArtistSummaryPageable | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/artists/search?query=${query}`,{
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json'
                },
                cache: 'no-cache',
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as ArtistSummaryPageable;
            return data ?? null;
        } catch (error) {
            console.error(`API ERROR: ${error}`);
            return null;
        }
    }

}