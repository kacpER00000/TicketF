import {EventItem, EventResponse, EventSummaryPageable} from "@/types/types";

export const EventApi = {

    getEventByEventId: async (eventId: string | number): Promise<EventItem | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/events/${eventId}`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                },
                cache: 'no-cache',
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as EventItem;
            return data ?? null;
        } catch (error){
            console.error("API Error: ", error);
            return null;
        }
    },

    getLatestEvents: async (): Promise<EventItem[]> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/events`, {
                method: "GET",
                headers: {
                    "Content-Type": "application/json",
                },
                cache: "no-store",
            });

            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return [];
            }

            const data = (await response.json()) as EventResponse;
            return data.content ?? [];
        } catch (error) {
            console.error("API Error: ", error);
            return [];
        }
    },

    getTrendingEvents: async (): Promise<EventItem[]> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/events/trending`, {
                method: "GET",
                headers: {
                    "Content-Type": "application/json",
                },
                cache: "no-store",
            });

            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return [];
            }
            const data = (await response.json()) as EventItem[];
            return data ?? [];
        } catch (error) {
            console.error("API Error: ", error);
            return [];
        }
    },

    getEventsByCityId: async (cityId: string | number, pageNumber:number = 0): Promise<EventSummaryPageable | null> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/cities/${cityId}/events?page=${pageNumber}`, {
                method: "GET",
                headers: {
                    "Content-Type": "application/json",
                },
                cache: "no-store",
            });

            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as EventSummaryPageable;
            return data ?? null;
        } catch (error) {
            console.error("API Error: ", error);
            return null;
        }
    },

    getEventsByLocationId: async (locationId: string | number, pageNumber:number = 0): Promise<EventSummaryPageable | null> => {
        try {
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/locations/${locationId}/events?page=${pageNumber}`, {
                method: "GET",
                headers: {
                    "Content-Type": "application/json",
                },
                cache: "no-store",
            });

            if (!response.ok) {
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            const data = (await response.json()) as EventSummaryPageable;
            return data ?? null;
        } catch (error) {
            console.error("API Error: ", error);
            return null;
        }
    }
}