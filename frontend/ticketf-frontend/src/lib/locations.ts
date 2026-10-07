import {LocationItem} from "@/types/types";

export const LocationAPI = {
    getLocationById: async (locationId: number | string): Promise<LocationItem | null> => {
        try{
            const response = await fetch(`${process.env.NEXT_PUBLIC_BACKEND}/locations/${locationId}`, {
                method: "GET",
                headers: {
                    "Content-Type": "application/json",
                }
            });
            if(!response.ok){
                console.error(`API ERROR: ${response.status} ${response.statusText}`);
                return null;
            }
            return (await response.json()) as LocationItem;
        } catch (error) {
            console.error("API Error: ", error);
            return null;
        }
    }
}