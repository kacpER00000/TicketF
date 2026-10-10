import {ArtistSummaryPageable, EventSummaryPageable, LocationSummaryPageable, SearchProposed} from "@/types/types";
import {format} from "date-fns";

export const SearchAPI = {
    searchProposed: async (query: string, from?: Date, to?: Date): Promise<SearchProposed | null> => {
        try{
            const params = new URLSearchParams();

            params.set('query', query);

            if (from) {
                params.set('startDate', format(from, 'yyyy-MM-dd'));
            }

            if (to) {
                params.set('endDate', format(to, 'yyyy-MM-dd'));
            }

            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/proposed-search?${params.toString()}`, {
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

    searchEvents: async (query: string, pageNumber: number, from?: Date, to?: Date): Promise<EventSummaryPageable | null> => {
        const params = new URLSearchParams();

        params.set('page', pageNumber.toString());
        params.set('query', query);

        if (from) {
            params.set('startDate', format(from, 'yyyy-MM-dd'));
        }

        if (to) {
            params.set('endDate', format(to, 'yyyy-MM-dd'));
        }

        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/events/search?${params.toString()}`, {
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

    searchLocations: async (query: string, pageNumber: number): Promise<LocationSummaryPageable | null> => {
        const params = new URLSearchParams();
        params.set('page', pageNumber.toString());
        params.set('query', query);
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/locations/search?${params.toString()}`, {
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

    searchArtists: async (query: string, pageNumber: number): Promise<ArtistSummaryPageable | null> => {
        const params = new URLSearchParams();
        params.set('page', pageNumber.toString());
        params.set('query', query);
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/artists/search?${params.toString()}`, {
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