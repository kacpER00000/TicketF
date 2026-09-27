import {EventItem, EventResponse} from "@/types/types";

export const EventApi = {
    getLatestEvents: async (): Promise<EventItem[]> => {
        try {
            const response = await fetch(`${process.env.BACKEND}/events`, {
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
            const response = await fetch(`${process.env.BACKEND}/events/trending`, {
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
    }
}